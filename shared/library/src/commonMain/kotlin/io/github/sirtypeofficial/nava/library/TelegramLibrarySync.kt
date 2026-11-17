// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.model.AccountIds
import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.model.SourceFilter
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

fun shouldScheduleTelegramDownload(linkedLocalCopyId: String?, completedLocalPath: String? = null): Boolean =
    linkedLocalCopyId.isNullOrBlank() && completedLocalPath.isNullOrBlank()

data class ChatSyncStatus(
    val chatId: Long,
    val songs: Int,
    val failed: Boolean,
)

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
    private val pageSize: Int = 100,
    private val maxParallel: Int = DEFAULT_PARALLEL,
    private val backoff: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) },
    private val downloads: TelegramDownloadScheduler = TelegramDownloadScheduler { },
) {
    private val gate = Mutex()

    suspend fun sync(): List<ChatSyncStatus> = gate.withLock {
        val selected = store.selectedChatIds()
        val known = store.cursors()
        val now = nowMs()
        val slots = Semaphore(maxParallel.coerceAtLeast(1))
        val outcomes = HashMap<Long, ChatSyncStatus>()
        val outcomesLock = Mutex()
        coroutineScope {
            for (chatId in selected) {
                launch {
                    slots.withPermit {
                        val status = importChatResilient(chatId, known[chatId] ?: 0L, now)
                        outcomesLock.withLock { outcomes[chatId] = status }
                    }
                }
            }
        }
        for (chatId in known.keys - selected) store.clearCursor(chatId)
        library.removeTelegramExcept(selected)
        library.rebuildDuplicatesNow(now)
        return selected.map { chatId ->
            outcomes[chatId] ?: ChatSyncStatus(chatId, songs = 0, failed = true)
        }
    }

    private suspend fun importChatResilient(chatId: Long, cursor: Long, now: Long): ChatSyncStatus {
        var attempt = 0
        while (attempt < MAX_ATTEMPTS) {
            try {
                client.prepareChat(chatId)
                val pass = try {
                    importChat(chatId, cursor, now)
                } finally {
                    client.releaseChat(chatId)
                }
                if (!pass.failed && pass.cursor != null) store.setCursor(chatId, pass.cursor)
                return songStatus(chatId, failed = pass.failed)
            } catch (error: TelegramRequestException) {
                val transient = error.type == AuthErrorType.FloodWait || error.type == AuthErrorType.Network
                if (!transient) return songStatus(chatId, failed = true)
                attempt++
                if (attempt >= MAX_ATTEMPTS) return songStatus(chatId, failed = true)
                val pause = if (error.type == AuthErrorType.FloodWait) {
                    error.retryAfterSeconds.coerceIn(1, 120).toLong() * 1_000L
                } else {
                    1_000L shl (attempt - 1).coerceAtMost(3)
                }
                backoff(pause)
            }
        }
        return songStatus(chatId, failed = true)
    }

    private suspend fun importChat(chatId: Long, cursor: Long, now: Long): ImportPass {
        var from = 0L
        var newest = cursor
        var pages = 0
        var seenCount = 0
        val seen = HashSet<Long>()
        while (pages < MAX_PAGES) {
            val page = client.audioPage(chatId, from, pageSize)
            if (page.failed) return ImportPass(cursor = null, failed = true)
            if (page.messages.isEmpty()) break
            pages++
            val fresh = page.messages.filter { seen.add(it.messageId) }
            if (fresh.isEmpty()) break
            newest = maxOf(newest, fresh.maxOf { it.messageId })
            val novel = if (cursor == 0L) fresh else fresh.filter { it.messageId > cursor }
            if (novel.isNotEmpty()) {
                val ready = novel.map { attachCompletedPath(it) }
                library.upsertTelegramTracks(ready, now)
                for (message in ready) {
                    val id = CopyIds.telegram(AccountIds.device, message.chatId, message.messageId)
                    val linked = library.linkedLocalCopy(id)
                    if (shouldScheduleTelegramDownload(linked, message.localPath)) downloads.schedule(message)
                }
            }
            seenCount += fresh.size
            val oldest = fresh.minOf { it.messageId }
            val next = page.nextFromMessageId
            val short = page.messages.size < pageSize
            val reachedTotal = page.totalCount > 0 && seenCount >= page.totalCount && short
            if (next == 0L || next == from || reachedTotal || (cursor != 0L && oldest <= cursor)) break
            from = next
        }
        val commit = if (newest > cursor) newest else null
        return ImportPass(cursor = commit, failed = false)
    }

    private suspend fun attachCompletedPath(message: TelegramAudio): TelegramAudio {
        if (!message.localPath.isNullOrBlank()) return message
        val path = runCatching { client.completedLocalPath(message.fileId) }.getOrNull()?.takeIf { it.isNotBlank() }
        return if (path == null) message else message.copy(localPath = path)
    }

    private suspend fun songStatus(chatId: Long, failed: Boolean): ChatSyncStatus {
        val songs = library.songs(
            LibraryQuery(filter = SourceFilter.Telegram, chatId = chatId),
            null,
            Int.MAX_VALUE,
        ).items.size
        return ChatSyncStatus(chatId = chatId, songs = songs, failed = failed)
    }

    private data class ImportPass(val cursor: Long?, val failed: Boolean)

    private companion object {
        const val MAX_PAGES = 200
        const val MAX_ATTEMPTS = 3
        const val DEFAULT_PARALLEL = 2
    }
}
