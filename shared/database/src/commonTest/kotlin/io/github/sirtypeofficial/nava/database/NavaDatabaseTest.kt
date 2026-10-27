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
            assertEquals(1, dao.countFavorites())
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
