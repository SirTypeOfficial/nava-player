// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import androidx.paging.testing.asSnapshot
import io.github.sirtypeofficial.nava.database.DuplicateClusterEntity
import io.github.sirtypeofficial.nava.database.NavaDatabase
import io.github.sirtypeofficial.nava.database.TrackCopyEntity
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.CopyId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class PlaylistRepositoryTest {
    @Test
    fun createTrimsPersianNamesAndRejectsBlank() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = playlists(db)
            val id = repository.create("  پلی‌لیست  ")
            assertEquals("پلی‌لیست", repository.observe(id).first()?.name)
            val again = repository.create("پلی‌لیست")
            assertNotEquals(id, again)
            assertEquals(2, repository.observeAll().first().size)
            assertFailsWith<IllegalArgumentException> { repository.create("  ") }
            assertFailsWith<IllegalArgumentException> { repository.create("") }
        } finally {
            db.close()
        }
    }

    @Test
    fun renameAndDelete() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = playlists(db)
            val id = repository.create("One")
            repository.rename(id, " دو ")
            assertEquals("دو", repository.observe(id).first()?.name)
            repository.delete(id)
            assertNull(repository.observe(id).first())
            assertEquals(emptyList(), repository.observeAll().first())
        } finally {
            db.close()
        }
    }

    @Test
    fun addSkipsDuplicateClusterAndEmptyPlaylistRemains() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val dao = db.libraryDao()
            dao.insertCluster(
                DuplicateClusterEntity("c", "L3", "a", "rules", 2, 1),
            )
            dao.upsertCopy(track("a", clusterId = "c"))
            dao.upsertCopy(track("b", clusterId = "c"))
            dao.upsertCopy(track("solo"))
            val repository = playlists(db)
            val id = repository.create("Mix")
            assertEquals(0, repository.observe(id).first()?.entries?.size)
            assertEquals(1, repository.addCopies(id, listOf(CopyId("a"), CopyId("b"))))
            assertEquals(listOf("a"), repository.observe(id).first()?.entries?.map { it.copyId.value })
            repository.addCopies(id, listOf(CopyId("solo")))
            repository.removeAt(id, 0)
            repository.removeAt(id, 0)
            val detail = repository.observe(id).first()
            assertEquals(0, detail?.entries?.size)
            assertEquals(listOf(id), repository.observeAll().first().map { it.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun moveKeepsContiguousPositions() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val dao = db.libraryDao()
            listOf("a", "b", "c").forEach { dao.upsertCopy(track(it)) }
            val repository = playlists(db)
            val id = repository.create("Order")
            repository.addCopies(id, listOf(CopyId("a"), CopyId("b"), CopyId("c")))
            repository.move(id, from = 0, to = 2)
            val entries = repository.observe(id).first()?.entries.orEmpty()
            assertEquals(listOf("b", "c", "a"), entries.map { it.copyId.value })
            assertEquals(listOf(0, 1, 2), entries.map { it.position })
        } finally {
            db.close()
        }
    }

    @Test
    fun pagesTracksInPositionOrder() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val dao = db.libraryDao()
            listOf("a", "b", "c").forEach { dao.upsertCopy(track(it)) }
            val repository = playlists(db)
            val id = repository.create("Order")
            repository.addCopies(id, listOf(CopyId("c"), CopyId("a"), CopyId("b")))
            val page = repository.pagedTracks(id).asSnapshot()
            assertEquals(listOf("c", "a", "b"), page.map { it.copyId.value })
            assertEquals(listOf(0, 1, 2), page.map { it.position })
            assertEquals(listOf("c", "a", "b"), repository.trackIds(id).map { it.value })
        } finally {
            db.close()
        }
    }
}

private fun playlists(db: NavaDatabase) = PlaylistRepositoryImpl(db.playlistDao()) { 10L }

private fun track(id: String, clusterId: String? = null) = TrackCopyEntity(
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
    manualPreferred = false,
    hidden = false,
    addedAtMs = 1,
    updatedAtMs = 1,
)
