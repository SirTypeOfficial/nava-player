// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.TrackCopyEntity
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class HomeRepositoryTest {
    @Test
    fun loadReadsPlaysOffTheClock() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = db.libraryDao()
            library.upsertCopy(copy("a", addedAtMs = 10))
            library.upsertCopy(copy("b", addedAtMs = 20))
            PlayStatsRepositoryImpl(db.playlistDao()).recordPlay("b", 999_000L)
            val now = 1_000_000L
            val model = HomeRepositoryImpl(library, db.playlistDao(), { now }, db.pinnedFolderDao()).load(0)
            assertEquals(Greeting.Night, model.greeting)
            val recent = model.shelves.first { it.kind == HomeShelfKind.RecentlyPlayed }
            assertEquals(listOf("b"), recent.items.map { (it as HomeItem.Track).copyId })
        } finally {
            db.close()
        }
    }
}

private fun copy(id: String, addedAtMs: Long) = TrackCopyEntity(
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
