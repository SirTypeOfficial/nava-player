// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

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
            assertEquals("v3", dao.meta(LibraryMetaKeys.SCHEMA_NOTE))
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
            assertEquals("Kept", dao.track("ms:external:9")?.title)
            assertEquals("kept", dao.meta(LibraryMetaKeys.SCHEMA_NOTE))
            assertEquals("Ada", dao.track("ms:external:9")?.artistDisplay)
            // Opening validated the migrated v3 schema against the entities; the new tables are readable and empty.
            // Writes are covered by the in-memory repository tests (file-backed writes are not supported by the host context).
            assertEquals(null, db.playlistDao().playlist("p1"))
        } finally {
            db.close()
            deleteDatabaseFile(path)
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
