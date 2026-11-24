// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.DuplicateClusterEntity
import io.github.sirtypeofficial.nava.database.TrackCopyEntity
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

/**
 * Pre-written acceptance test for 0.8.5 item q9a (backlog #9). Agents must not edit.
 * A started song goes to the top of Recently played at once (play count unchanged);
 * Most played still needs a counted play.
 */
class RecentlyPlayedStartTest {
    @Test
    fun startedSongIsFirstInRecentlyPlayedButNotInMostPlayed() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = db.libraryDao()
            val dao = db.playlistDao()
            library.upsertCopy(copy("a1", 1))
            library.upsertCopy(copy("a2", 2))
            val stats = PlayStatsRepositoryImpl(dao)
            val smart = SmartPlaylists(dao) { 10_000L }

            stats.recordPlay("a1", 1_000)
            stats.recordStart("a2", 2_000)

            val recent = smart.recentlyPlayed()
            assertEquals(listOf("a2", "a1"), recent.map { it.clusterKey })
            assertEquals(0, recent.first { it.clusterKey == "a2" }.playCount)
            assertEquals(listOf("a1"), smart.mostPlayed().map { it.clusterKey })

            stats.recordPlay("a2", 2_500)
            assertEquals(1, smart.mostPlayed().first { it.clusterKey == "a2" }.playCount)

            stats.recordStart("a1", 3_000)
            val again = smart.recentlyPlayed()
            assertEquals("a1", again.first().clusterKey)
            assertEquals(1, again.first().playCount)
        } finally {
            db.close()
        }
    }

    @Test
    fun anOlderStartNeverMovesLastPlayedBack() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            db.libraryDao().upsertCopy(copy("a1", 1))
            val dao = db.playlistDao()
            val stats = PlayStatsRepositoryImpl(dao)
            stats.recordStart("a1", 5_000)
            stats.recordStart("a1", 4_000)
            assertEquals(5_000L, dao.stat("a1")?.lastPlayedAtMs)
            assertEquals(0, dao.stat("a1")?.playCount)
        } finally {
            db.close()
        }
    }

    @Test
    fun aStartedDuplicateCopyIsStoredOnItsCluster() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = db.libraryDao()
            library.insertCluster(DuplicateClusterEntity("c1", "L3", "d1", "rules", 2, 1))
            library.upsertCopy(copy("d1", 1, clusterId = "c1", preferred = true))
            library.upsertCopy(copy("d2", 1, clusterId = "c1"))
            val dao = db.playlistDao()
            PlayStatsRepositoryImpl(dao).recordStart("d2", 6_000)
            val recent = SmartPlaylists(dao) { 10_000L }.recentlyPlayed()
            assertEquals(listOf("c1"), recent.map { it.clusterKey })
            assertTrue(dao.stat("d2") == null)
        } finally {
            db.close()
        }
    }
}

private fun copy(
    id: String,
    addedAtMs: Long,
    clusterId: String? = null,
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
    sourceKind = "mediaStore",
    clusterId = clusterId,
    manualPreferred = preferred,
    hidden = false,
    addedAtMs = addedAtMs,
    updatedAtMs = addedAtMs,
)
