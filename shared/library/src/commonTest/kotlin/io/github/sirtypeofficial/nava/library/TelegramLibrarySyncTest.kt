// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.AccountIds
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.model.LibraryQuery
import io.github.sirtypeofficial.nava.model.SourceFilter
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.telegram.AuthState
import io.github.sirtypeofficial.nava.telegram.DownloadProgress
import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import io.github.sirtypeofficial.nava.telegram.TelegramChat
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

class TelegramLibrarySyncTest {
    @Test
    fun pagesThenImportsOnlyNewerMessagesAndDropsUnselectedChats() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            val items = mutableListOf(
                audio(1, 5),
                audio(1, 4),
                audio(1, 3),
                audio(1, 2),
                audio(1, 1),
            )
            val store = MemoryImportStore()
            store.setSelectedChatIds(setOf(1L))
            val sync = TelegramLibrarySync(PagingClient(items), library, store, nowMs = { 20L }, pageSize = 2)
            sync.sync()
            assertEquals(setOf(1L, 2L, 3L, 4L, 5L), messageIds(library, 1))
            assertEquals(5L, store.cursor(1))
            assertEquals(180_000, telegramRow(library, 1, 5).copy.durationMs)
            assertEquals("Ada", telegramRow(library, 1, 5).copy.artists.single())
            assertEquals(
                CopyIds.telegram(AccountIds.device, 1, 5).value to 5,
                library.telegramFileIds().entries.single { it.key.endsWith(":5") }.toPair(),
            )

            items += audio(1, 6, title = "Newer")
            sync.sync()
            assertEquals(setOf(1L, 2L, 3L, 4L, 5L, 6L), messageIds(library, 1))
            assertEquals(6L, store.cursor(1))
            assertEquals("Newer", telegramRow(library, 1, 6).copy.title)

            library.upsertTelegramTracks(listOf(audio(9, 8, title = "Dropped")), 20L)
            sync.sync()
            assertTrue(messageIds(library, 9).isEmpty())
            assertEquals(6, messageIds(library, 1).size)
            assertEquals(null, store.cursors()[9L])
        } finally {
            db.close()
        }
    }

    @Test
    fun sameUniqueIdAndMatchingLocalFilePreferTheLocalCopy() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            library.replaceMediaStoreScan(
                listOf(
                    LocalCopyDraft(
                        volumeName = "external",
                        mediaStoreId = 4,
                        title = "Night",
                        artist = "Someone",
                        album = null,
                        durationMs = 180_000,
                        bitrateBps = 128_000,
                        codec = AudioCodec.Mp3,
                        lossless = false,
                        sizeBytes = 5_000,
                        displayPath = "/Music/Night.mp3",
                        mtimeEpochMs = 5,
                        relativeFolder = "/Music",
                    ),
                ),
                "gen",
                10L,
            )
            val items = listOf(
                audio(3, 10, unique = "same-file", title = "Night", performer = "Band", fileId = 70, size = 5_000),
                audio(3, 11, unique = "same-file", title = "Night", performer = "Band", fileId = 71, size = 5_000),
            )
            val store = MemoryImportStore()
            store.setSelectedChatIds(setOf(3L))
            TelegramLibrarySync(PagingClient(items.toMutableList()), library, store, nowMs = { 30L }, pageSize = 10).sync()
            val all = library.songs(LibraryQuery(), null, 20).items
            assertEquals(3, all.size)
            val preferred = all.single { it.isPreferred }
            assertEquals(SourceKind.MediaStore, preferred.copy.source)
            assertEquals(3, preferred.clusterSize)
            val hidden = library.songs(LibraryQuery(hideDuplicates = true), null, 20).items
            assertEquals(listOf(preferred.copy.id), hidden.map { it.copy.id })
        } finally {
            db.close()
        }
    }
}

class TelegramLogoutCleanupTest {
    @Test
    fun logoutAndClosedRemoveTelegramRowsAndKeepLocal() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            library.replaceMediaStoreScan(
                listOf(
                    LocalCopyDraft(
                        volumeName = "external",
                        mediaStoreId = 1,
                        title = "Local",
                        artist = "Ada",
                        album = null,
                        durationMs = 60_000,
                        bitrateBps = null,
                        codec = AudioCodec.Mp3,
                        lossless = false,
                        sizeBytes = 10,
                        displayPath = "/Music/Local.mp3",
                        mtimeEpochMs = 1,
                        relativeFolder = "/Music",
                    ),
                ),
                "gen",
                1L,
            )
            library.upsertTelegramTracks(listOf(audio(4, 2, title = "Remote")), 1L)
            val favorites = FavoritesRepositoryImpl(db.playlistDao()) { 1L }
            favorites.toggle("local-key", FavoriteSource.Local)
            favorites.toggle("tg-key", FavoriteSource.Telegram)
            val store = MemoryImportStore()
            store.setSelectedChatIds(setOf(4L))
            store.setCursor(4L, 2L)
            val auth = MutableStateFlow<AuthState>(AuthState.NeedsCredentials)
            var cleared = 0
            val finished = Channel<Unit>(capacity = 4)
            val cleanup = TelegramLogoutCleanup(
                auth = auth,
                library = library,
                favorites = favorites,
                store = store,
                onCleared = {
                    cleared++
                    finished.trySend(Unit)
                },
                scope = this,
                nowMs = { 8L },
            )
            cleanup.start()
            advanceUntilIdle()
            auth.value = AuthState.Closed
            advanceUntilIdle()
            assertEquals(1, library.songs(LibraryQuery(filter = SourceFilter.Telegram), null, 10).items.size)
            assertEquals(0, cleared)
            auth.value = AuthState.Ready
            advanceUntilIdle()
            auth.value = AuthState.LoggingOut
            advanceUntilIdle()
            finished.receive()
            assertEquals(0, library.songs(LibraryQuery(filter = SourceFilter.Telegram), null, 10).items.size)
            assertEquals(1, library.songs(LibraryQuery(filter = SourceFilter.OnDevice), null, 10).items.size)
            assertEquals(false, favorites.isFavorite("tg-key"))
            assertEquals(true, favorites.isFavorite("local-key"))
            assertEquals(emptySet(), store.selectedChatIds())
            assertEquals(emptyMap(), store.cursors())
            assertEquals(1, cleared)
            auth.value = AuthState.Closed
            advanceUntilIdle()
            finished.receive()
            assertEquals(1, library.songs(LibraryQuery(filter = SourceFilter.OnDevice), null, 10).items.size)
        } finally {
            db.close()
        }
    }
}

private class MemoryImportStore : TelegramImportStore {
    private val chats = mutableSetOf<Long>()
    private val cursorMap = mutableMapOf<Long, Long>()

    override suspend fun selectedChatIds(): Set<Long> = chats.toSet()

    override suspend fun setSelectedChatIds(ids: Set<Long>) {
        chats.clear()
        chats += ids
    }

    override suspend fun cursors(): Map<Long, Long> = cursorMap.toMap()

    override suspend fun setCursor(chatId: Long, messageId: Long) {
        cursorMap[chatId] = messageId
    }

    override suspend fun clearCursor(chatId: Long) {
        cursorMap.remove(chatId)
    }

    override suspend fun clear() {
        chats.clear()
        cursorMap.clear()
    }

    suspend fun cursor(chatId: Long): Long = cursorMap[chatId] ?: 0L
}

private class PagingClient(private val items: List<TelegramAudio>) : TelegramClient {
    override val authState: StateFlow<AuthState> = MutableStateFlow(AuthState.Ready)
    override suspend fun setCredentials(apiId: Int, apiHash: String) = Unit
    override suspend fun submitPhone(phone: String) = Unit
    override suspend fun submitCode(code: String) = Unit
    override suspend fun submitPassword(password: String) = Unit
    override suspend fun logOut() = Unit
    override suspend fun chats(): List<TelegramChat> = emptyList()

    override suspend fun audioMessages(chatId: Long, fromMessageId: Long, limit: Int): List<TelegramAudio> {
        val all = items.filter { it.chatId == chatId }.sortedByDescending { it.messageId }
        val window = if (fromMessageId == 0L) all else all.filter { it.messageId <= fromMessageId }
        return window.take(limit)
    }

    override fun downloadFile(fileId: Int, priority: Int, offset: Long, limit: Long): Flow<DownloadProgress> = emptyFlow()
}

private fun audio(
    chatId: Long,
    messageId: Long,
    unique: String = "u-$chatId-$messageId",
    title: String = "Song $messageId",
    performer: String = "Ada",
    fileId: Int = messageId.toInt(),
    size: Long = 1_000,
) = TelegramAudio(
    chatId = chatId,
    messageId = messageId,
    fileId = fileId,
    fileUniqueId = unique,
    title = title,
    performer = performer,
    durationSec = 180,
    size = size,
    mimeType = "audio/mpeg",
    fileName = "$title.mp3",
)

private suspend fun messageIds(library: LibraryRepository, chatId: Long): Set<Long> =
    library.songs(LibraryQuery(filter = SourceFilter.Telegram, chatId = chatId), null, 50)
        .items
        .map { it.copy.id.value.substringAfterLast(':').toLong() }
        .toSet()

private suspend fun telegramRow(library: LibraryRepository, chatId: Long, messageId: Long) =
    library.songs(LibraryQuery(filter = SourceFilter.Telegram, chatId = chatId), null, 50)
        .items
        .single { it.copy.id == CopyIds.telegram(AccountIds.device, chatId, messageId) }
