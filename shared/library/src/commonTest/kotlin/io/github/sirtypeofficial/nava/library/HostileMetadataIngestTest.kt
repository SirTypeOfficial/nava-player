// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.model.MetadataSanitizer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

/** Pre-written acceptance test for item m5: hostile tags are cleaned before they are stored. Agents must not edit. */
class HostileMetadataIngestTest {
    private fun draft(id: Long, title: String, artist: String?, album: String?) = LocalCopyDraft(
        volumeName = "external",
        mediaStoreId = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = 180_000,
        bitrateBps = null,
        codec = AudioCodec.Mp3,
        lossless = false,
        sizeBytes = 1_000L + id,
        displayPath = "/storage/emulated/0/Music/NavaHostile/h$id.mp3",
        mtimeEpochMs = 5,
        relativeFolder = "Music/NavaHostile",
    )

    @Test
    fun storedTextHasNoControlCharactersAndStaysBounded() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val drafts = listOf(
                draft(1, "Nul\u0000Inside Title", "Artist\u0000Two", "Album\u0000X"),
                draft(2, "Ctl\u0001\u0007\u001b[31mRed\u007f", "Tab\tNew\nLine", "\ufeffBOM Album"),
                draft(3, "\u202eevil.mp3\u202c Title", "\u2067Isolate\u2069", null),
                draft(4, "Very long title ".repeat(400), "A".repeat(5000), "B".repeat(5000)),
                draft(5, "Lone \uD83D Surrogate", null, null),
            )
            repository.replaceMediaStoreScan(drafts, generation = "g1", nowEpochMs = 10)
            for (d in drafts) {
                val row = db.libraryDao().track(CopyIds.mediaStore("external", d.mediaStoreId).value)
                assertNotNull(row, "row ${d.mediaStoreId} missing")
                for (value in listOf(row.title, row.artistDisplay, row.albumDisplay.orEmpty(), row.titleFolded, row.artistFolded)) {
                    assertFalse(MetadataSanitizer.hasUnsafeChars(value), "unsafe text stored for ${d.mediaStoreId}")
                    assertTrue(value.length <= MetadataSanitizer.MAX_TEXT_CHARS, "unbounded text stored for ${d.mediaStoreId}")
                }
            }
            assertEquals(
                "Nul, Inside Title",
                db.libraryDao().track(CopyIds.mediaStore("external", 1).value)?.title,
            )
        } finally {
            db.close()
        }
    }
}
