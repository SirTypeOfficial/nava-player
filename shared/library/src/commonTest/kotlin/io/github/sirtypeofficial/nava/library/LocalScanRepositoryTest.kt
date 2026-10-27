// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.LibraryMetaKeys
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.AudioCodec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class LocalScanRepositoryTest {
    @Test
    fun secondScanUpdatesTheSameCopies() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val drafts = listOf(draft(1, "A"), draft(2, "B"))
            val first = repository.replaceMediaStoreScan(drafts, "gen-1", 10)
            assertEquals(2, first.upserted)
            assertEquals(2, repository.observeSongs().first().size)
            assertEquals(1, repository.observeArtists().first().size)
            assertEquals(1, repository.observeAlbums().first().size)
            val second = repository.replaceMediaStoreScan(drafts, "gen-2", 11)
            assertEquals(0, second.removed)
            assertEquals(2, repository.observeSongs().first().size)
            assertEquals("gen-2", repository.readMeta(LibraryMetaKeys.MEDIASTORE_GENERATION))
            assertNotNull(repository.readMeta(LibraryMetaKeys.LAST_LOCAL_SCAN_MS))
        } finally {
            db.close()
        }
    }

    @Test
    fun storedHashIsKeptUntilTheFileChanges() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            repository.replaceMediaStoreScan(listOf(draft(1, "A").copy(fastHash = "h1")), "g", 1)
            repository.replaceMediaStoreScan(listOf(draft(1, "A")), "g2", 2)
            assertEquals("h1", repository.loadMediaStoreCopies().single().fastHash)
            val known = repository.loadMediaStoreCopies()
            repository.writeMediaStoreMetadata(
                listOf(draft(1, "A").copy(reuseStoredHash = false)),
                known,
                3,
            ) {}
            assertNull(repository.loadMediaStoreCopies().single().fastHash)
            repository.updateMediaStoreHashes(listOf(MediaStoreHashUpdate("external", 1, "h2")), 4)
            assertEquals("h2", repository.loadMediaStoreCopies().single().fastHash)
        } finally {
            db.close()
        }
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
