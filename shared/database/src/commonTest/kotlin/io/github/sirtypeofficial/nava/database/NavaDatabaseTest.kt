// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import androidx.paging.PagingSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class NavaDatabaseTest {
    @Test
    fun insertsTelegramAndLocalCopiesAndCascadesChildRows() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val dao = db.libraryDao()
            assertEquals("v8", dao.meta(LibraryMetaKeys.SCHEMA_NOTE))
            dao.upsertCopy(copy("tg:demo:1:2", "telegram"))
            dao.upsertTelegram(
                TelegramAudioEntity(
                    copyId = "tg:demo:1:2",
                    accountId = "demo",
                    chatId = 1,
                    messageId = 2,
                    remoteUniqueId = "remote",
                    remoteFileId = "file",
                    mime = "audio/mpeg",
                    fileName = "a.mp3",
                    caption = null,
                    messageEpochSec = 10,
                    downloaded = false,
                    localPath = null,
                ),
            )
            dao.upsertCopy(copy("ms:external:5", "mediaStore"))
            dao.upsertLocalAudio(
                LocalAudioEntity(
                    copyId = "ms:external:5",
                    locatorKind = "mediaStore",
                    mediaStoreId = 5,
                    volumeName = "external",
                    documentUri = null,
                    displayPath = "/Music/b.mp3",
                    sizeBytes = 100,
                    mtimeMs = 20,
                    relativeFolder = "/Music",
                    safRootId = null,
                ),
            )
            assertEquals("tg:demo:1:2", dao.track("tg:demo:1:2")?.id)
            assertEquals("ms:external:5", dao.localAudio("ms:external:5")?.copyId)
            assertEquals("remote", dao.telegramAudio("tg:demo:1:2")?.remoteUniqueId)
            dao.deleteCopies(listOf("tg:demo:1:2"))
            assertNull(dao.track("tg:demo:1:2"))
            assertNull(dao.telegramAudio("tg:demo:1:2"))
            assertEquals("/Music/b.mp3", dao.localAudio("ms:external:5")?.displayPath)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrationFromVersion2KeepsLibraryRows() = runTest {
        val path = createVersion2Fixture()
        val db = openNavaDatabaseFile(path, Dispatchers.IO)
        try {
            val dao = db.libraryDao()
            val kept = dao.track("ms:external:9")
            assertEquals("Kept", kept?.title)
            assertEquals("kept", dao.meta(LibraryMetaKeys.SCHEMA_NOTE))
            assertEquals("Ada", kept?.artistDisplay)
            assertEquals(null, kept?.replayGainTrackDb)
            assertEquals(false, kept?.replayGainSeen)
            // Opening validated the migrated v5 schema against the entities; the new tables are readable and empty.
            // Writes are covered by the in-memory repository tests (file-backed writes are not supported by the host context).
            assertEquals(null, db.playlistDao().playlist("p1"))
        } finally {
            db.close()
            deleteDatabaseFile(path)
        }
    }

    @Test
    fun migrationFromVersion5AddsHiddenItemsAndKeepsRows() = runTest {
        val path = createVersion5Fixture()
        val db = openNavaDatabaseFile(path, Dispatchers.IO)
        try {
            val dao = db.libraryDao()
            assertEquals("Kept", dao.track("ms:external:9")?.title)
            assertEquals("kept", dao.meta(LibraryMetaKeys.SCHEMA_NOTE))
            assertEquals("Ada", dao.track("ms:external:9")?.artistDisplay)
            assertEquals(emptyList(), dao.hiddenItems())
            assertEquals(emptyList(), db.pinnedFolderDao().all())
        } finally {
            db.close()
            deleteDatabaseFile(path)
        }
    }

    @Test
    fun migrationToVersion8KeepsRowsAndAddsPinnedFolders() = runTest {
        val path = createVersion5Fixture()
        val db = openNavaDatabaseFile(path, Dispatchers.IO)
        try {
            assertEquals("Kept", db.libraryDao().track("ms:external:9")?.title)
            assertEquals("kept", db.libraryDao().meta(LibraryMetaKeys.SCHEMA_NOTE))
            assertEquals("Ada", db.libraryDao().track("ms:external:9")?.artistDisplay)
            assertEquals(emptyList(), db.pinnedFolderDao().all())
        } finally {
            db.close()
            deleteDatabaseFile(path)
        }
    }

    @Test
    fun localCopyLinkRoundTripsAndSizeQueryUsesTheIndexedColumn() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val dao = db.libraryDao()
            dao.upsertCopy(copy("ms:external:5", "telegram_downloaded").copy(sizeBytes = 42))
            dao.upsertLocalAudio(
                LocalAudioEntity(
                    copyId = "ms:external:5",
                    locatorKind = "mediaStore",
                    mediaStoreId = 5,
                    volumeName = "external",
                    documentUri = null,
                    displayPath = "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Audio/a.mp3",
                    sizeBytes = 42,
                    mtimeMs = 20,
                    relativeFolder = "Android/media/org.telegram.messenger/Telegram/Telegram Audio",
                    safRootId = null,
                ),
            )
            dao.upsertCopy(copy("tg:demo:1:2", "telegram").copy(sizeBytes = 42))
            dao.upsertTelegram(
                TelegramAudioEntity(
                    copyId = "tg:demo:1:2",
                    accountId = "demo",
                    chatId = 1,
                    messageId = 2,
                    remoteUniqueId = "remote",
                    remoteFileId = "9",
                    mime = "audio/mpeg",
                    fileName = "a.mp3",
                    caption = null,
                    messageEpochSec = 10,
                    downloaded = false,
                    localPath = null,
                    localCopyId = "ms:external:5",
                ),
            )
            assertEquals("ms:external:5", dao.telegramAudio("tg:demo:1:2")?.localCopyId)
            val found = dao.localCopiesBySize(42)
            assertEquals(listOf("ms:external:5"), found.map { it.id })
            assertEquals(emptyList(), dao.localCopiesBySize(7).map { it.id })
            assertEquals("ms:external:5", dao.telegramLocalLinks().single().localCopyId)
        } finally {
            db.close()
        }
    }

    @Test
    fun replayGainColumnsRoundTrip() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val dao = db.libraryDao()
            dao.upsertCopy(
                copy("ms:external:5", "mediaStore").copy(
                    replayGainTrackDb = -6.5f,
                    replayGainTrackPeak = 0.5f,
                    replayGainAlbumDb = -3f,
                    replayGainAlbumPeak = 1f,
                    replayGainSeen = true,
                ),
            )
            val row = dao.track("ms:external:5")
            assertEquals(-6.5f, row?.replayGainTrackDb)
            assertEquals(0.5f, row?.replayGainTrackPeak)
            assertEquals(-3f, row?.replayGainAlbumDb)
            assertEquals(1f, row?.replayGainAlbumPeak)
            assertEquals(true, row?.replayGainSeen)
            val gain = dao.replayGain("ms:external:5")
            assertEquals(-6.5f, gain?.trackGainDb)
            assertEquals(1f, gain?.albumPeak)
        } finally {
            db.close()
        }
    }

    @Test
    fun playlistEntriesPageInPositionOrder() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val dao = db.playlistDao()
            dao.insertPlaylist(PlaylistEntity("p", "P", 1, 1))
            dao.insertEntry(PlaylistEntryEntity("p", 2, "k2", "c", "/c"))
            dao.insertEntry(PlaylistEntryEntity("p", 0, "k0", "a", "/a"))
            dao.insertEntry(PlaylistEntryEntity("p", 1, "k1", "b", "/b"))
            val source = dao.entriesPaging("p")
            val loaded = source.load(
                PagingSource.LoadParams.Refresh(
                    key = null,
                    loadSize = 10,
                    placeholdersEnabled = false,
                ),
            ) as PagingSource.LoadResult.Page<Int, PlaylistEntryRow>
            assertEquals(listOf(0, 1, 2), loaded.data.map { it.position })
            assertEquals(listOf("a", "b", "c"), loaded.data.map { it.copyId })
        } finally {
            db.close()
        }
    }
}

private fun copy(id: String, source: String) = TrackCopyEntity(
    id = id,
    accountScope = "device",
    title = id,
    artistDisplay = "Artist",
    albumDisplay = null,
    durationMs = 60_000,
    bitrateBps = null,
    codec = "Mp3",
    lossless = false,
    sizeBytes = 10,
    fastHash = null,
    sourceKind = source,
    clusterId = null,
    manualPreferred = false,
    hidden = false,
    addedAtMs = 1,
    updatedAtMs = 1,
)
