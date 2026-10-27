// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.DuplicateClusterEntity
import io.github.sirtypeofficial.nava.database.TrackCopyEntity
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.CopyId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class SmartPlaylistQueryTest {
    @Test
    fun fixedClockBucketsCapTieBreakLogout() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = db.libraryDao()
            val dao = db.playlistDao()
            for (index in 1..100) {
                library.upsertCopy(track("a$index", addedAtMs = index.toLong()))
            }
            library.insertCluster(DuplicateClusterEntity("c101", "L3", "dup1", "rules", 2, 1))
            library.upsertCopy(track("dup1", addedAtMs = 101, clusterId = "c101", preferred = true))
            library.upsertCopy(track("dup2", addedAtMs = 101, clusterId = "c101"))
            library.insertCluster(DuplicateClusterEntity("tg", "L3", "tg1", "rules", 1, 1))
            library.upsertCopy(track("tg1", addedAtMs = 50, clusterId = "tg", source = "telegram"))

            var now = 10_000L
            val clock = { now }
            val stats = PlayStatsRepositoryImpl(dao)
            val favorites = FavoritesRepositoryImpl(dao, clock)
            stats.recordPlay("tg1", 4_000)
            now = 5_000
            favorites.toggle("tg", FavoriteSource.Telegram)
            library.deleteCopies(listOf("tg1"))
            favorites.clearTelegram()

            stats.recordPlay("a99", 6_000)
            stats.recordPlay("a99", 7_000)
            stats.recordPlay("dup1", 7_500)
            stats.recordPlay("dup1", 8_000)
            now = 7_000
            favorites.toggle("a100", FavoriteSource.Local)
            now = 9_000
            favorites.toggle("c101", FavoriteSource.Local)
            now = 10_000
            val smart = SmartPlaylists(dao, clock)

            val recent = smart.recentlyPlayed()
            assertEquals(listOf("c101", "a99"), recent.map { it.clusterKey })
            assertEquals(1, recent.count { it.clusterKey == "c101" })
            assertEquals(2, recent.first().playCount)
            assertFalse(recent.any { it.clusterKey == "tg" })

            val most = smart.mostPlayed()
            assertEquals(listOf("c101", "a99"), most.map { it.clusterKey })
            assertTrue(most.all { it.playCount >= 1 })

            val added = smart.recentlyAdded()
            assertEquals(100, added.size)
            assertEquals("c101", added.first().clusterKey)
            assertEquals("dup1", added.first().copyId)
            assertFalse(added.any { it.clusterKey == "a1" })
            assertFalse(added.any { it.clusterKey == "tg" })
            assertEquals(1, added.count { it.clusterKey == "c101" })

            val hearts = smart.favorites()
            assertEquals(listOf("c101", "a100"), hearts.map { it.clusterKey })
            assertFalse(hearts.any { it.clusterKey == "tg" })

            val never = smart.neverPlayed().map { it.clusterKey }
            assertTrue("a100" in never)
            assertTrue("a1" in never)
            assertFalse("c101" in never)
            assertFalse("a99" in never)
            assertFalse("tg" in never)
        } finally {
            db.close()
        }
    }

    @Test
    fun manualReorderDoesNotChangeRecentlyAdded() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = db.libraryDao()
            library.upsertCopy(track("old", addedAtMs = 10))
            library.upsertCopy(track("new", addedAtMs = 20))
            val clock = { 100L }
            val smart = SmartPlaylists(db.playlistDao(), clock)
            val before = smart.recentlyAdded().map { it.clusterKey }
            val playlists = PlaylistRepositoryImpl(db.playlistDao(), clock)
            val id = playlists.create("Manual")
            playlists.addCopies(id, listOf(CopyId("old"), CopyId("new")))
            playlists.move(id, from = 0, to = 1)
            assertEquals(before, smart.recentlyAdded().map { it.clusterKey })
            assertEquals(listOf("new", "old"), before)
        } finally {
            db.close()
        }
    }
}

private fun track(
    id: String,
    addedAtMs: Long,
    clusterId: String? = null,
    source: String = "mediaStore",
    preferred: Boolean = false,
) = TrackCopyEntity(
    id = id,
    accountScope = "device",
    title = id,
    artistDisplay = "Ada",
    albumDisplay = null,
    durationMs = 180_000,
    bitrateBps = null,
    codec = "Mp3",
    lossless = false,
    sizeBytes = 10,
    fastHash = null,
    sourceKind = source,
    clusterId = clusterId,
    manualPreferred = preferred,
    hidden = false,
    addedAtMs = addedAtMs,
    updatedAtMs = addedAtMs,
)
