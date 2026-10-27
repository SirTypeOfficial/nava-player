// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.LocalAudioEntity
import io.github.sirtypeofficial.nava.database.TelegramAudioEntity
import io.github.sirtypeofficial.nava.database.TrackCopyEntity
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class M3uImportExportTest {
    @Test
    fun threeLineFixtureMatchesTwoAndSkipsOne() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val dao = db.libraryDao()
            dao.upsertCopy(copy("ms:external:1", "mediaStore", "آهنگ"))
            dao.upsertLocalAudio(local("ms:external:1", "/Music/local.mp3"))
            dao.upsertCopy(copy("tg:demo:1:2", "telegram", "Remote"))
            dao.upsertTelegram(telegram("tg:demo:1:2", "tg-file-1"))
            val repository = PlaylistRepositoryImpl(db.playlistDao()) { 10L }
            val result = repository.importM3u("Imported", FIXTURE)
            assertFalse(result.isError)
            assertEquals(1, result.skipped)
            assertEquals(listOf("ms:external:1", "tg:demo:1:2"), result.matched.map { it.copyId })
            val detail = repository.observe(result.playlistId!!).first()
            assertEquals(listOf("ms:external:1", "tg:demo:1:2"), detail?.entries?.map { it.copyId.value })
            assertEquals("/Music/local.mp3", detail?.entries?.get(0)?.locator)
            assertEquals("nava://telegram/file/tg-file-1", detail?.entries?.get(1)?.locator)
        } finally {
            db.close()
        }
    }

    @Test
    fun exportRoundTripsTheTwoRows() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val dao = db.libraryDao()
            dao.upsertCopy(copy("ms:external:1", "mediaStore", "آهنگ"))
            dao.upsertLocalAudio(local("ms:external:1", "/Music/local.mp3"))
            dao.upsertCopy(copy("tg:demo:1:2", "telegram", "Remote"))
            dao.upsertTelegram(telegram("tg:demo:1:2", "tg-file-1"))
            val repository = PlaylistRepositoryImpl(db.playlistDao()) { 10L }
            val first = repository.importM3u("Imported", FIXTURE)
            val exported = repository.exportM3u(first.playlistId!!)
            assertTrue(exported.startsWith("#EXTM3U"))
            assertTrue(exported.contains("#EXTINF:"))
            assertTrue(exported.contains("/Music/local.mp3"))
            assertTrue(exported.contains("nava://telegram/file/tg-file-1"))
            assertTrue(exported.contains("آهنگ"))
            assertFalse(exported.contains("api_hash"))
            assertFalse(exported.contains("do not export"))
            val again = repository.importM3u("Round", exported)
            assertEquals(0, again.skipped)
            assertEquals(listOf("ms:external:1", "tg:demo:1:2"), again.matched.map { it.copyId })
        } finally {
            db.close()
        }
    }

    @Test
    fun zeroMatchesCreatesNoPlaylist() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = PlaylistRepositoryImpl(db.playlistDao()) { 10L }
            val result = repository.importM3u("Missing", "/Music/missing.mp3\n")
            assertTrue(result.isError)
            assertEquals(1, result.skipped)
            assertNull(result.playlistId)
            assertEquals(emptyList(), repository.observeAll().first())
        } finally {
            db.close()
        }
    }
}

private const val FIXTURE = """
/Music/local.mp3
nava://telegram/file/tg-file-1
/Music/missing.mp3
"""

private fun copy(id: String, source: String, title: String) = TrackCopyEntity(
    id = id,
    accountScope = "device",
    title = title,
    artistDisplay = "Ada",
    albumDisplay = null,
    durationMs = 180_000,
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

private fun local(id: String, path: String) = LocalAudioEntity(
    copyId = id,
    locatorKind = "mediaStore",
    mediaStoreId = 1,
    volumeName = "external",
    documentUri = null,
    displayPath = path,
    sizeBytes = 10,
    mtimeMs = 1,
    relativeFolder = "/Music",
    safRootId = null,
)

private fun telegram(id: String, uniqueId: String) = TelegramAudioEntity(
    copyId = id,
    accountId = "demo",
    chatId = 1,
    messageId = 2,
    remoteUniqueId = uniqueId,
    remoteFileId = "file",
    mime = "audio/mpeg",
    fileName = "a.mp3",
    caption = "do not export",
    messageEpochSec = 10,
    downloaded = false,
    localPath = null,
)
