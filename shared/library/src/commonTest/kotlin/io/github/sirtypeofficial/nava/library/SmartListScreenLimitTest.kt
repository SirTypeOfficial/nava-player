// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.TrackCopyEntity
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

/** Pre-written acceptance test for item lib2 (Library smart rows open up to 1000 songs). Agents must not edit. */
class SmartListScreenLimitTest {
    @Test
    fun screenListsReturnUpToOneThousandInTheRightOrder() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = db.libraryDao()
            val dao = db.playlistDao()
            for (i in 1..1200) library.upsertCopy(track(key(i), addedAtMs = i.toLong()))
            val stats = PlayStatsRepositoryImpl(dao)
            for (i in 1..1100) {
                val count = (i % 5) + 1
                for (k in 0 until count) stats.recordPlay(key(i), 100_000L + i * 10L + k)
            }
            // Stats for a song that no longer exists must never show up or shrink the list.
            repeat(9) { stats.recordPlay("ghost", 999_999L) }
            val smart = SmartPlaylists(dao, clock = { 1_000_000_000L })

            assertEquals(1000, SMART_LIST_SCREEN_LIMIT)

            val recent = smart.recentlyPlayed(SMART_LIST_SCREEN_LIMIT)
            assertEquals(1000, recent.size)
            assertEquals(key(1100), recent.first().clusterKey)
            assertEquals(key(101), recent.last().clusterKey)
            assertFalse(recent.any { it.clusterKey == "ghost" })
            assertEquals(recent.sortedByDescending { it.lastPlayedAtMs }, recent)

            val most = smart.mostPlayed(SMART_LIST_SCREEN_LIMIT)
            assertEquals(1000, most.size)
            assertEquals(key(1099), most.first().clusterKey)
            assertEquals(5, most.first().playCount)
            assertFalse(most.any { it.clusterKey == "ghost" })
            assertEquals(
                most.sortedWith(compareByDescending<SmartPlaylistRow> { it.playCount }.thenByDescending { it.lastPlayedAtMs }),
                most,
            )

            val added = smart.recentlyAdded(SMART_LIST_SCREEN_LIMIT)
            assertEquals(1000, added.size)
            assertEquals(key(1200), added.first().clusterKey)
            assertEquals(key(201), added.last().clusterKey)

            assertEquals(100, smart.recentlyAdded().size)
            assertEquals(100, smart.recentlyPlayed().size)
        } finally {
            db.close()
        }
    }

    private fun key(i: Int) = "t" + i.toString().padStart(4, '0')
}

private fun track(id: String, addedAtMs: Long) = TrackCopyEntity(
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
    clusterId = null,
    manualPreferred = false,
    hidden = false,
    addedAtMs = addedAtMs,
    updatedAtMs = addedAtMs,
)
