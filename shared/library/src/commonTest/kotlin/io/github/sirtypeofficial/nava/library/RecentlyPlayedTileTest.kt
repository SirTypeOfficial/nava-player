// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.LocalAudioEntity
import io.github.sirtypeofficial.nava.database.TrackCopyEntity
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

/**
 * A recently played row whose stored title is a raw media id uses the file's display title, or the file name when
 * that is all there is. Missing album and media ids are the placeholder-cover path in the tile.
 */
class RecentlyPlayedTileTest {
    @Test
    fun rawMediaIdUsesTheFileTitleAndKeepsRealArtworkIds() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = db.libraryDao()
            val id = "ms:external:89111"
            library.upsertCopy(copy(id, "mp3_89111"))
            library.upsertLocalAudio(
                local(id, "/Music/Artist - Scars.mp3", mediaStoreId = 89111L, albumId = 4L),
            )
            PlayStatsRepositoryImpl(db.playlistDao()).recordStart(id, 5_000)
            val row = SmartPlaylists(db.playlistDao()) { 10_000L }.recentlyPlayed().single()
            assertEquals("Scars", row.title)
            assertEquals(4L, row.mediaStoreAlbumId)
            assertEquals(89111L, row.mediaStoreId)
        } finally {
            db.close()
        }
    }

    @Test
    fun rawMediaIdWithoutTagsFallsBackToTheFileNameAndPlaceholderCover() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = db.libraryDao()
            val id = "ms:external:89111"
            library.upsertCopy(copy(id, "mp3_89111"))
            library.upsertLocalAudio(local(id, "/Telegram/mp3_89111.mp3", mediaStoreId = null, albumId = null))
            PlayStatsRepositoryImpl(db.playlistDao()).recordStart(id, 5_000)
            val row = SmartPlaylists(db.playlistDao()) { 10_000L }.recentlyPlayed().single()
            assertEquals("mp3_89111", row.title)
            assertNull(row.mediaStoreAlbumId)
            assertNull(row.mediaStoreId)
        } finally {
            db.close()
        }
    }

    @Test
    fun hostileTitleDoesNotBecomeTheMediaId() {
        val title = songDisplayTitle("mp3_89111\u0000", "/Music/Scars.mp3", "mp3_89111")
        assertEquals("Scars", title)
    }

    @Test
    fun aTransitionWritesOneHistoryRowPerCountedSong() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val dao = db.playlistDao()
            val stats = PlayStatsRepositoryImpl(dao)
            stats.recordStart("old", 1_000)
            assertEquals(0, dao.history().size)
            stats.recordPlay("old", 2_000)
            stats.recordStart("new", 3_000)
            assertEquals(listOf("old"), dao.history().map { it.clusterKey })
            stats.recordPlay("new", 4_000)
            assertEquals(listOf("old", "new"), dao.history().map { it.clusterKey })
        } finally {
            db.close()
        }
    }
}

private fun copy(id: String, title: String) = TrackCopyEntity(
    id = id,
    accountScope = "device",
    title = title,
    artistDisplay = "",
    albumDisplay = null,
    durationMs = 180_000,
    bitrateBps = null,
    codec = "Mp3",
    lossless = false,
    sizeBytes = 10,
    fastHash = null,
    sourceKind = "mediaStore",
    clusterId = null,
    manualPreferred = false,
    hidden = false,
    addedAtMs = 1,
    updatedAtMs = 1,
)

private fun local(id: String, path: String, mediaStoreId: Long?, albumId: Long?) = LocalAudioEntity(
    copyId = id,
    locatorKind = "mediaStore",
    mediaStoreId = mediaStoreId,
    volumeName = "external",
    documentUri = null,
    displayPath = path,
    sizeBytes = 10,
    mtimeMs = 1,
    relativeFolder = "/Music",
    safRootId = null,
    mediaStoreAlbumId = albumId,
)
