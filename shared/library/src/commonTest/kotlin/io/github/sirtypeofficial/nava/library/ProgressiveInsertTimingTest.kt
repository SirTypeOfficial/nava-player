// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.local.SCAN_COMMIT_PAGE
import io.github.sirtypeofficial.nava.model.AudioCodec
import kotlin.system.measureTimeMillis
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/**
 * Host timing for a 5,000-row library. The line `progressive-scan firstPageMs=…`
 * is the number to copy into docs/PROGRESS.md after the operator runs the gate.
 * A device cold start is not measured here.
 */
class ProgressiveInsertTimingTest {
    @Test
    fun firstPageIsQueryableBeforeTheRemainingRowsAreInserted() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val rows = (1..ROW_COUNT).map { index -> draft(index.toLong(), "Song $index") }
            val pages = rows.chunked(SCAN_COMMIT_PAGE)
            var firstPageMs = 0L
            val totalMs = measureTimeMillis {
                pages.forEachIndexed { index, page ->
                    val pageMs = measureTimeMillis {
                        repository.writeMediaStoreMetadata(page, emptyList(), 1L, prune = false) {}
                    }
                    if (index == 0) {
                        firstPageMs = pageMs
                        assertEquals(SCAN_COMMIT_PAGE, repository.observeSongs().first().size)
                    }
                }
            }
            assertEquals(ROW_COUNT, repository.observeSongs().first().size)
            assertTrue(firstPageMs <= totalMs)
            println("progressive-scan firstPageMs=$firstPageMs totalMs=$totalMs rows=$ROW_COUNT page=$SCAN_COMMIT_PAGE")
        } finally {
            db.close()
        }
    }

    private fun draft(id: Long, title: String) = LocalCopyDraft(
        volumeName = "external",
        mediaStoreId = id,
        title = title,
        artist = "Ada",
        album = "Ones",
        durationMs = 60_000,
        bitrateBps = 128_000,
        codec = AudioCodec.Mp3,
        lossless = false,
        sizeBytes = 1_000,
        displayPath = "/Music/$title.mp3",
        mtimeEpochMs = 5,
        relativeFolder = "/Music",
    )

    private companion object {
        const val ROW_COUNT = 5_000
    }
}
