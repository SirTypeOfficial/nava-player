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
 * Pre-written acceptance test for 0.8.5 item r6a (owner backlog #6). Agents must not edit.
 * Library gets a "Recently picked" list next to Recently played / Most played. Its songs are the ones picked in Search
 * (SettingsRepository.searchPicks, newest first). Songs that are gone are skipped; a duplicate shows once.
 */
class RecentlyPickedListTest {
    @Test
    fun picksKeepTheirOrderSkipMissingSongsAndShowDuplicatesOnce() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = db.libraryDao()
            library.upsertCopy(pick("p1"))
            library.upsertCopy(pick("p2"))
            library.insertCluster(DuplicateClusterEntity("c1", "L3", "d1", "rules", 2, 1))
            library.upsertCopy(pick("d1", clusterId = "c1", preferred = true))
            library.upsertCopy(pick("d2", clusterId = "c1"))
            val smart = SmartPlaylists(db.playlistDao()) { 10_000L }

            val rows = smart.recentlyPicked(listOf("p2", "gone", "d2", "d1", "p1", "p2"))

            assertEquals(listOf("p2", "c1", "p1"), rows.map { it.clusterKey })
        } finally {
            db.close()
        }
    }

    @Test
    fun noPicksMeansAnEmptyList() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            db.libraryDao().upsertCopy(pick("p1"))
            assertTrue(SmartPlaylists(db.playlistDao()) { 10_000L }.recentlyPicked(emptyList()).isEmpty())
        } finally {
            db.close()
        }
    }
}

private fun pick(id: String, clusterId: String? = null, preferred: Boolean = false) = TrackCopyEntity(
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
    addedAtMs = 1,
    updatedAtMs = 1,
)
