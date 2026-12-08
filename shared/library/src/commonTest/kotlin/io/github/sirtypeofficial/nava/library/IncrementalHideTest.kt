// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.AudioCodec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class IncrementalHideTest {
    @Test
    fun hidingOneSongInALargeLibraryDoesNotRebuildTheOtherRows() = runTest(timeout = 3.minutes) {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao(), sharingScope = scope)
            val drafts = ArrayList<LocalCopyDraft>(5_000)
            for (id in 1L..5_000L) drafts.add(hideDraft(id, "Song $id", "Music"))
            // Metadata only. A full scan also rebuilds the duplicate graph, which compares every
            // local pair and is unrelated to hiding one song.
            repository.writeMediaStoreMetadata(drafts, emptyList(), 10L, prune = false) {}
            val first = repository.observeSongs().first { it.size == 5_000 }
            val built = repository.rowMaterializations
            assertTrue(built >= 5_000)
            val kept = first.first { it.copy.title == "Song 1" }
            repository.hideSong("ms:external:5000", 5_000, "Song 5000")
            val after = repository.observeSongs().first { it.size == 4_999 }
            assertEquals(built, repository.rowMaterializations)
            assertSame(kept, after.first { it.copy.title == "Song 1" })
            assertTrue(after.none { it.copy.title == "Song 5000" })
            repository.unhide(HIDDEN_KIND_SONG, "ms:5000")
            val restored = repository.observeSongs().first { it.size == 5_000 }
            assertEquals(built + 1, repository.rowMaterializations)
            assertSame(kept, restored.first { it.copy.title == "Song 1" })
        } finally {
            scope.cancel()
            db.close()
        }
    }

    @Test
    fun folderHideAndUnhideReuseRowsThatStayVisible() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao(), sharingScope = scope)
            repository.replaceMediaStoreScan(
                listOf(
                    hideDraft(1, "Inside", "Music/Secret"),
                    hideDraft(2, "Open", "Music"),
                    hideDraft(3, "Also", "Music"),
                ),
                "g",
                10,
            )
            val first = repository.observeSongs().first { it.size == 3 }
            val built = repository.rowMaterializations
            val open = first.first { it.copy.title == "Open" }
            repository.hideFolder("Music/Secret", "Secret")
            val hidden = repository.observeSongs().first { it.size == 2 }
            assertEquals(built, repository.rowMaterializations)
            assertSame(open, hidden.first { it.copy.title == "Open" })
            repository.unhide(HIDDEN_KIND_FOLDER, "Music/Secret")
            val back = repository.observeSongs().first { it.size == 3 }
            assertEquals(built + 1, repository.rowMaterializations)
            assertSame(open, back.first { it.copy.title == "Open" })
            assertTrue(back.any { it.copy.title == "Inside" })
        } finally {
            scope.cancel()
            db.close()
        }
    }
}

private fun hideDraft(id: Long, title: String, folder: String) = LocalCopyDraft(
    volumeName = "external",
    mediaStoreId = id,
    title = title,
    artist = "Ada",
    album = "Ones",
    durationMs = 60_000,
    bitrateBps = 128_000,
    codec = AudioCodec.Mp3,
    lossless = false,
    sizeBytes = 1_000 + id,
    displayPath = "/$folder/$title.mp3",
    mtimeEpochMs = id,
    relativeFolder = folder,
)
