// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.model.AccountIds
import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.telegram.AuthErrorType
import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import io.github.sirtypeofficial.nava.telegram.TelegramRequestException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

fun interface TelegramDownloadScheduler {
    suspend fun schedule(audio: TelegramAudio)
}

fun shouldScheduleTelegramDownload(linkedLocalCopyId: String?): Boolean = linkedLocalCopyId.isNullOrBlank()

/** TDLib starts only after credentials or a previous session. A local index never needs it. */
fun shouldStartTelegram(hasCredentials: Boolean, hadSession: Boolean): Boolean = hasCredentials || hadSession

interface TelegramImportStore {
    suspend fun selectedChatIds(): Set<Long>
    suspend fun setSelectedChatIds(ids: Set<Long>)
    suspend fun cursors(): Map<Long, Long>
    suspend fun setCursor(chatId: Long, messageId: Long)
    suspend fun clearCursor(chatId: Long)
    suspend fun clear()
}

class TelegramLibrarySync(
    private val client: TelegramClient,
    private val library: LibraryRepository,
    private val store: TelegramImportStore,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val pageSize: Int = 50,
    private val maxParallel: Int = DEFAULT_PARALLEL,
    private val backoff: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) },
    private val downloads: TelegramDownloadScheduler = TelegramDownloadScheduler { },
) {
    private val gate = Mutex()

    suspend fun sync() = gate.withLock {
        val selected = store.selectedChatIds()
        val known = store.cursors()
        val now = nowMs()
        val slots = Semaphore(maxParallel.coerceAtLeast(1))
        coroutineScope {
            for (chatId in selected) {
                launch {
                    slots.withPermit {
                        importChatResilient(chatId, known[chatId] ?: 0L, now)
                    }
                }
            }
        }
        for (chatId in known.keys - selected) store.clearCursor(chatId)
        library.removeTelegramExcept(selected)
        library.rebuildDuplicatesNow(now)
    }

    private suspend fun importChatResilient(chatId: Long, cursor: Long, now: Long) {
        var attempt = 0
        while (attempt < MAX_ATTEMPTS) {
            try {
                importChat(chatId, cursor, now)
                return
            } catch (error: TelegramRequestException) {
                val transient = error.type == AuthErrorType.FloodWait || error.type == AuthErrorType.Network
                if (!transient) return
                attempt++
                if (attempt >= MAX_ATTEMPTS) return
                val pause = if (error.type == AuthErrorType.FloodWait) {
                    error.retryAfterSeconds.coerceIn(1, 120).toLong() * 1_000L
                } else {
                    1_000L shl (attempt - 1).coerceAtMost(3)
                }
                backoff(pause)
            }
        }
    }

    private suspend fun importChat(chatId: Long, cursor: Long, now: Long) {
        var from = 0L
        var newest = cursor
        var pages = 0
        val seen = HashSet<Long>()
        while (pages < MAX_PAGES) {
            val page = client.audioMessages(chatId, from, pageSize)
            if (page.isEmpty()) break
            pages++
            val fresh = page.filter { seen.add(it.messageId) }
            if (fresh.isEmpty()) break
            newest = maxOf(newest, fresh.maxOf { it.messageId })
            val novel = if (cursor == 0L) fresh else fresh.filter { it.messageId > cursor }
            if (novel.isNotEmpty()) {
                library.upsertTelegramTracks(novel, now)
                for (message in novel) {
                    val id = CopyIds.telegram(AccountIds.device, message.chatId, message.messageId)
                    if (shouldScheduleTelegramDownload(library.linkedLocalCopy(id))) downloads.schedule(message)
                }
            }
            val oldest = fresh.minOf { it.messageId }
            if ((cursor != 0L && oldest <= cursor) || oldest == from) break
            from = oldest
        }
        if (newest > cursor) store.setCursor(chatId, newest)
    }

    private companion object {
        const val MAX_PAGES = 200
        const val MAX_ATTEMPTS = 3
        const val DEFAULT_PARALLEL = 2
    }
}
