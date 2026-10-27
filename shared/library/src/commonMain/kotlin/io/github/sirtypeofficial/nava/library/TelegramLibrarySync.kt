// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.telegram.TelegramClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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
) {
    private val gate = Mutex()

    suspend fun sync() = gate.withLock {
        val selected = store.selectedChatIds()
        val known = store.cursors()
        val now = nowMs()
        for (chatId in selected) importChat(chatId, known[chatId] ?: 0L, now)
        for (chatId in known.keys - selected) store.clearCursor(chatId)
        library.removeTelegramExcept(selected)
        library.rebuildDuplicatesNow(now)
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
            if (novel.isNotEmpty()) library.upsertTelegramTracks(novel, now)
            val oldest = fresh.minOf { it.messageId }
            if ((cursor != 0L && oldest <= cursor) || oldest == from) break
            from = oldest
        }
        if (newest > cursor) store.setCursor(chatId, newest)
    }

    private companion object {
        const val MAX_PAGES = 200
    }
}
