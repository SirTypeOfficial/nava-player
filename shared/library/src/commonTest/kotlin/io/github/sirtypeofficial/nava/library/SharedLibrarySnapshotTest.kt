// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.AudioCodec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/**
 * 0.8.3 UI performance: every screen used to start its own full-table Room query through observeSongs().
 * With a sharing scope the repository keeps ONE warm snapshot that all screens read.
 */
class SharedLibrarySnapshotTest {
    @Test
    fun songsAreOneSharedSnapshotWhenASharingScopeIsGiven() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao(), sharingScope = scope)
            repository.replaceMediaStoreScan(drafts = listOf(snapshotDraft(1, "One")), generation = "g1", nowEpochMs = 10)
            val first = repository.observeSongs().first { it.isNotEmpty() }
            val second = repository.observeSongs().first { it.isNotEmpty() }
            assertSame(first, second, "a second screen must reuse the cached list, not re-query and re-map")
        } finally {
            scope.cancel()
            db.close()
        }
    }

    @Test
    fun sharedSnapshotFollowsLibraryChanges() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao(), sharingScope = scope)
            repository.replaceMediaStoreScan(drafts = listOf(snapshotDraft(1, "One")), generation = "g1", nowEpochMs = 10)
            assertEquals(1, repository.observeSongs().first { it.isNotEmpty() }.size)
            repository.replaceMediaStoreScan(
                drafts = listOf(snapshotDraft(1, "One"), snapshotDraft(2, "Two")),
                generation = "g2",
                nowEpochMs = 20,
            )
            val rows = repository.observeSongs().first { it.size == 2 }
            assertEquals(listOf("One", "Two"), rows.map { it.copy.title }.sorted())
        } finally {
            scope.cancel()
            db.close()
        }
    }

    @Test
    fun withoutAScopeTheRepositoryStillWorks() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            repository.replaceMediaStoreScan(drafts = listOf(snapshotDraft(3, "Three")), generation = "g1", nowEpochMs = 10)
            assertEquals(listOf("Three"), repository.observeSongs().first { it.isNotEmpty() }.map { it.copy.title })
        } finally {
            db.close()
        }
    }
}

private fun snapshotDraft(id: Long, title: String) = LocalCopyDraft(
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
    mediaStoreAlbumId = null,
)
