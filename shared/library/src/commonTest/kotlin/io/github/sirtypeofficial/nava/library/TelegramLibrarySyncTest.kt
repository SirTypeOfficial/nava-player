// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.AccountIds
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.model.SourceFilter
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.telegram.AuthErrorType
import io.github.sirtypeofficial.nava.telegram.AuthState
import io.github.sirtypeofficial.nava.telegram.DownloadProgress
import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import io.github.sirtypeofficial.nava.telegram.TelegramAudioPage
import io.github.sirtypeofficial.nava.telegram.TelegramChat
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import io.github.sirtypeofficial.nava.telegram.TelegramRequestException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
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
            assertEquals(1, all.size)
            val preferred = all.single()
            assertEquals(SourceKind.MediaStore, preferred.copy.source)
            assertTrue(preferred.isPreferred)
            assertEquals(3, preferred.clusterSize)
            val hidden = library.songs(LibraryQuery(hideDuplicates = true), null, 20).items
            assertEquals(listOf(preferred.copy.id), hidden.map { it.copy.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun linkedTelegramDownloadSchedulesNoDownloadAndShowsOneRow() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            val folder = "Android/media/org.telegram.messenger/Telegram/Telegram Audio"
            library.replaceMediaStoreScan(
                listOf(
                    LocalCopyDraft(
                        volumeName = "external",
                        mediaStoreId = 4,
                        title = "Night",
                        artist = "Ada",
                        album = null,
                        durationMs = 180_000,
                        bitrateBps = null,
                        codec = AudioCodec.Mp3,
                        lossless = false,
                        sizeBytes = 5_000,
                        displayPath = "/storage/emulated/0/$folder/Night.mp3",
                        mtimeEpochMs = 5,
                        relativeFolder = folder,
                    ),
                ),
                "gen",
                10L,
            )
            val scheduled = mutableListOf<Int>()
            val store = MemoryImportStore()
            store.setSelectedChatIds(setOf(3L))
            val items = mutableListOf(
                audio(3, 10, title = "Night", fileId = 70, size = 5_000),
                audio(3, 11, title = "Other", fileId = 71, size = 9_000),
            )
            TelegramLibrarySync(
                PagingClient(items),
                library,
                store,
                nowMs = { 30L },
                pageSize = 10,
                downloads = TelegramDownloadScheduler { scheduled += it.fileId },
            ).sync()
            assertEquals(listOf(71), scheduled)
            val linked = library.linkedLocalCopy(CopyIds.telegram(AccountIds.device, 3, 10))
            assertEquals(CopyIds.mediaStore("external", 4).value, linked)
            val visible = library.songs(LibraryQuery(hideDuplicates = true), null, 20).items
            val downloaded = visible.single { it.copy.source == SourceKind.TelegramDownloaded }
            assertEquals("Night", downloaded.copy.title)
            assertTrue(downloaded.isPreferred)
            assertEquals(1, visible.count { it.copy.source == SourceKind.Telegram })
        } finally {
            db.close()
        }
    }

    @Test
    fun floodWaitBacksOffThenResumesFromTheCursor() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            library.upsertTelegramTracks(listOf(audio(1, 4, title = "Kept")), 1L)
            val store = MemoryImportStore()
            store.setSelectedChatIds(setOf(1L))
            store.setCursor(1L, 4L)
            var calls = 0
            val delays = mutableListOf<Long>()
            val client = HookClient { _, _, _ ->
                calls++
                if (calls == 1) throw TelegramRequestException(AuthErrorType.FloodWait, retryAfterSeconds = 3)
                listOf(audio(1, 8, title = "Newer"), audio(1, 4, title = "Kept"))
            }
            TelegramLibrarySync(
                client,
                library,
                store,
                nowMs = { 20L },
                pageSize = 10,
                backoff = { delays += it },
            ).sync()
            assertEquals(listOf(3_000L), delays)
            assertEquals(setOf(4L, 8L), messageIds(library, 1))
            assertEquals(8L, store.cursor(1))
        } finally {
            db.close()
        }
    }

    @Test
    fun transientFailureKeepsImportedTracksAndTheCursor() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            library.upsertTelegramTracks(listOf(audio(1, 4, title = "Kept"), audio(9, 1, title = "Drop")), 1L)
            val store = MemoryImportStore()
            store.setSelectedChatIds(setOf(1L))
            store.setCursor(1L, 4L)
            val client = HookClient { _, _, _ -> throw TelegramRequestException(AuthErrorType.Network) }
            TelegramLibrarySync(client, library, store, nowMs = { 20L }, backoff = {}).sync()
            assertEquals(setOf(4L), messageIds(library, 1))
            assertTrue(messageIds(library, 9).isEmpty())
            assertEquals(4L, store.cursor(1))
        } finally {
            db.close()
        }
    }

    @Test
    fun syncsAtMostTwoChatsAtOnce() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            val store = MemoryImportStore()
            store.setSelectedChatIds(setOf(1L, 2L, 3L, 4L))
            var inFlight = 0
            var peak = 0
            val entered = Channel<Unit>(8)
            val release = Channel<Unit>(8)
            val client = HookClient { _, _, _ ->
                inFlight++
                peak = maxOf(peak, inFlight)
                entered.send(Unit)
                release.receive()
                inFlight--
                emptyList()
            }
            val job = launch {
                TelegramLibrarySync(
                    client,
                    library,
                    store,
                    nowMs = { 1L },
                    pageSize = 1,
                    maxParallel = 2,
                ).sync()
            }
            entered.receive()
            entered.receive()
            assertEquals(2, peak)
            assertEquals(2, inFlight)
            release.send(Unit)
            release.send(Unit)
            entered.receive()
            entered.receive()
            assertEquals(2, peak)
            release.send(Unit)
            release.send(Unit)
            job.join()
            assertEquals(0, inFlight)
        } finally {
            db.close()
        }
    }

    @Test
    fun errorMidwayDoesNotAdvanceTheCursor() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            library.upsertTelegramTracks(listOf(audio(1, 4, title = "Kept")), 1L)
            val store = MemoryImportStore()
            store.setSelectedChatIds(setOf(1L))
            store.setCursor(1L, 4L)
            var calls = 0
            val client = object : PagingClient(emptyList()) {
                override suspend fun audioPage(chatId: Long, fromMessageId: Long, limit: Int): TelegramAudioPage {
                    calls++
                    if (calls == 1) {
                        return TelegramAudioPage(
                            messages = listOf(audio(1, 8, title = "Newer")),
                            totalCount = 3,
                            nextFromMessageId = 8L,
                        )
                    }
                    return TelegramAudioPage(emptyList(), totalCount = 3, nextFromMessageId = 0L, failed = true)
                }
            }
            val status = TelegramLibrarySync(client, library, store, nowMs = { 20L }, pageSize = 10).sync()
            assertEquals(4L, store.cursor(1))
            assertEquals(setOf(4L, 8L), messageIds(library, 1))
            assertEquals(true, status.single().failed)
            assertEquals(2, calls)
        } finally {
            db.close()
        }
    }

    @Test
    fun unknownErrorDoesNotMarkTheChatDone() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            library.upsertTelegramTracks(listOf(audio(1, 4, title = "Kept")), 1L)
            val store = MemoryImportStore()
            store.setSelectedChatIds(setOf(1L))
            store.setCursor(1L, 4L)
            val client = HookClient { _, _, _ -> throw TelegramRequestException(AuthErrorType.Unknown) }
            val status = TelegramLibrarySync(client, library, store, nowMs = { 20L }).sync()
            assertEquals(4L, store.cursor(1))
            assertEquals(setOf(4L), messageIds(library, 1))
            assertEquals(true, status.single().failed)
        } finally {
            db.close()
        }
    }

    @Test
    fun stopsWhenTheReportedTotalIsReached() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            val store = MemoryImportStore()
            store.setSelectedChatIds(setOf(1L))
            var calls = 0
            val client = object : PagingClient(emptyList()) {
                override suspend fun audioPage(chatId: Long, fromMessageId: Long, limit: Int): TelegramAudioPage {
                    calls++
                    if (calls > 1) error("should stop after the total")
                    return TelegramAudioPage(
                        messages = listOf(audio(1, 2), audio(1, 1)),
                        totalCount = 2,
                        nextFromMessageId = 1L,
                    )
                }
            }
            val status = TelegramLibrarySync(client, library, store, nowMs = { 20L }, pageSize = 10).sync()
            assertEquals(1, calls)
            assertEquals(2L, store.cursor(1))
            assertEquals(setOf(1L, 2L), messageIds(library, 1))
            assertEquals(false, status.single().failed)
            assertEquals(2, status.single().songs)
        } finally {
            db.close()
        }
    }

    @Test
    fun completedTdlibFileIsStoredAndNotScheduled() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            val store = MemoryImportStore()
            store.setSelectedChatIds(setOf(1L))
            val path = "/storage/emulated/0/Telegram/Telegram Audio/Night.mp3"
            var scheduled = 0
            val client = object : PagingClient(listOf(audio(1, 1, title = "Night", fileId = 70, size = 5_000))) {
                override suspend fun completedLocalPath(fileId: Int): String? = if (fileId == 70) path else null
            }
            TelegramLibrarySync(
                client,
                library,
                store,
                nowMs = { 20L },
                downloads = TelegramDownloadScheduler { scheduled++ },
            ).sync()
            assertEquals(0, scheduled)
            assertEquals(path, library.telegramLocalLinks()[CopyIds.telegram(AccountIds.device, 1, 1).value])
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
            var had = false
            val cleanup = TelegramLogoutCleanup(
                auth = auth,
                library = library,
                favorites = favorites,
                store = store,
                onCleared = { cleared++ },
                scope = backgroundScope,
                nowMs = { 8L },
                hadSession = { had },
                setHadSession = { had = it },
            )
            cleanup.start()
            advanceUntilIdle()
            auth.value = AuthState.Closed
            advanceUntilIdle()
            assertEquals(1, library.songs(LibraryQuery(filter = SourceFilter.Telegram), null, 10).items.size)
            assertEquals(0, cleared)
            auth.value = AuthState.Ready
            advanceUntilIdle()
            eventually { had }
            auth.value = AuthState.LoggingOut
            advanceUntilIdle()
            eventually { cleared == 1 }
            assertEquals(0, library.songs(LibraryQuery(filter = SourceFilter.Telegram), null, 10).items.size)
            assertEquals(1, library.songs(LibraryQuery(filter = SourceFilter.OnDevice), null, 10).items.size)
            assertEquals(false, favorites.isFavorite("tg-key"))
            assertEquals(true, favorites.isFavorite("local-key"))
            assertEquals(emptySet(), store.selectedChatIds())
            assertEquals(emptyMap(), store.cursors())
            assertEquals(1, cleared)
            auth.value = AuthState.Closed
            advanceUntilIdle()
            assertEquals(1, cleared)
            assertEquals(1, library.songs(LibraryQuery(filter = SourceFilter.OnDevice), null, 10).items.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun preLoginCloseWipesWhenTheSessionFlagIsSet() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            library.upsertTelegramTracks(listOf(audio(4, 2, title = "Remote")), 1L)
            val favorites = FavoritesRepositoryImpl(db.playlistDao()) { 1L }
            favorites.toggle("tg-key", FavoriteSource.Telegram)
            val store = MemoryImportStore()
            store.setCursor(4L, 2L)
            var had = true
            val auth = MutableStateFlow<AuthState>(AuthState.WaitPhone)
            var cleared = 0
            TelegramLogoutCleanup(
                auth = auth,
                library = library,
                favorites = favorites,
                store = store,
                onCleared = { cleared++ },
                scope = backgroundScope,
                hadSession = { had },
                setHadSession = { had = it },
                credentialsStored = { true },
            ).start()
            advanceUntilIdle()
            eventually { !had }
            assertEquals(0, library.songs(LibraryQuery(filter = SourceFilter.Telegram), null, 10).items.size)
            assertEquals(false, favorites.isFavorite("tg-key"))
            assertEquals(emptyMap(), store.cursors())
            assertEquals(false, had)
            assertEquals(1, cleared)
            auth.value = AuthState.Closed
            advanceUntilIdle()
            assertEquals(1, cleared)
        } finally {
            db.close()
        }
    }

    @Test
    fun freshInstallDoesNotWipe() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            library.upsertTelegramTracks(listOf(audio(4, 2, title = "Remote")), 1L)
            var had = false
            var cleared = 0
            val auth = MutableStateFlow<AuthState>(AuthState.Closed)
            TelegramLogoutCleanup(
                auth = auth,
                library = library,
                favorites = FavoritesRepositoryImpl(db.playlistDao()) { 1L },
                store = MemoryImportStore(),
                onCleared = { cleared++ },
                scope = backgroundScope,
                hadSession = { had },
                setHadSession = { had = it },
                credentialsStored = { false },
            ).start()
            advanceUntilIdle()
            auth.value = AuthState.WaitPhone
            advanceUntilIdle()
            auth.value = AuthState.NeedsCredentials
            advanceUntilIdle()
            assertEquals(1, library.songs(LibraryQuery(filter = SourceFilter.Telegram), null, 10).items.size)
            assertEquals(0, cleared)
            assertEquals(false, had)
        } finally {
            db.close()
        }
    }

    @Test
    fun missingCredentialsWipeOnlyAfterASession() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            library.upsertTelegramTracks(listOf(audio(4, 2, title = "Remote")), 1L)
            var had = true
            val auth = MutableStateFlow<AuthState>(AuthState.NeedsCredentials)
            TelegramLogoutCleanup(
                auth = auth,
                library = library,
                favorites = FavoritesRepositoryImpl(db.playlistDao()) { 1L },
                store = MemoryImportStore(),
                scope = backgroundScope,
                hadSession = { had },
                setHadSession = { had = it },
                credentialsStored = { false },
            ).start()
            advanceUntilIdle()
            eventually { !had }
            assertEquals(0, library.songs(LibraryQuery(filter = SourceFilter.Telegram), null, 10).items.size)
            assertEquals(false, had)
            auth.value = AuthState.NeedsCredentials
            advanceUntilIdle()
            assertEquals(false, had)
        } finally {
            db.close()
        }
    }

    @Test
    fun indexedFileLinksATelegramMessageAndDoesNotScheduleADownload() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            val uri = "content://docs/night"
            library.replaceExternalScan(
                sourceId = "saf:tree",
                presentDocumentUris = setOf(uri),
                changed = listOf(
                    LocalCopyDraft(
                        volumeName = "external",
                        mediaStoreId = 0,
                        title = "Night",
                        artist = "Ada",
                        album = "Hits",
                        durationMs = 180_000,
                        bitrateBps = 128_000,
                        codec = AudioCodec.Mp3,
                        lossless = false,
                        sizeBytes = 5_000,
                        displayPath = "Music/Telegram/Night.mp3",
                        mtimeEpochMs = 5,
                        relativeFolder = "Music/Telegram",
                        documentUri = uri,
                        sourceId = "saf:tree",
                    ),
                ),
                nowEpochMs = 10,
            )
            assertEquals(false, shouldStartTelegram(hasCredentials = false, hadSession = false))
            assertTrue(library.telegramFileIds().isEmpty())
            val store = MemoryImportStore()
            store.setSelectedChatIds(setOf(1L))
            var scheduled = 0
            val sync = TelegramLibrarySync(
                client = PagingClient(listOf(audio(1, 1, title = "Night", size = 5_000))),
                library = library,
                store = store,
                nowMs = { 20L },
                downloads = TelegramDownloadScheduler { scheduled++ },
            )
            sync.sync()
            assertEquals(0, scheduled)
            assertEquals(
                CopyIds.saf(uri).value,
                library.linkedLocalCopy(CopyIds.telegram(AccountIds.device, 1, 1)),
            )
        } finally {
            db.close()
        }
    }
}

/** Room runs on real IO threads, so wait in real time for the background collector. */
private suspend fun eventually(condition: suspend () -> Boolean) {
    withContext(Dispatchers.Default) {
        withTimeout(5_000) {
            while (!condition()) delay(10)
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

private open class PagingClient(private val items: List<TelegramAudio>) : TelegramClient {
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

    override suspend fun downloadedPrefixSize(fileId: Int, offset: Long): Long = 0L

    override fun downloadFile(fileId: Int, priority: Int, offset: Long, limit: Long): Flow<DownloadProgress> = emptyFlow()
}

private class HookClient(
    private val audio: suspend (chatId: Long, fromMessageId: Long, limit: Int) -> List<TelegramAudio>,
) : TelegramClient {
    override val authState: StateFlow<AuthState> = MutableStateFlow(AuthState.Ready)
    override suspend fun setCredentials(apiId: Int, apiHash: String) = Unit
    override suspend fun submitPhone(phone: String) = Unit
    override suspend fun submitCode(code: String) = Unit
    override suspend fun submitPassword(password: String) = Unit
    override suspend fun logOut() = Unit
    override suspend fun chats(): List<TelegramChat> = emptyList()
    override suspend fun audioMessages(chatId: Long, fromMessageId: Long, limit: Int): List<TelegramAudio> =
        audio(chatId, fromMessageId, limit)
    override suspend fun downloadedPrefixSize(fileId: Int, offset: Long): Long = 0L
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
