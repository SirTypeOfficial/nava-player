// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.testing.asSnapshot
import io.github.sirtypeofficial.nava.database.LibraryMetaKeys
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.Page
import io.github.sirtypeofficial.nava.model.PageCursor
import io.github.sirtypeofficial.nava.model.SourceFilter
import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class LibraryPagingTest {
    @Test
    fun refreshAppendAndEnd() = runTest {
        val source = libraryListPagingSource((1..5).toList())
        val refresh = source.load(refresh(null, 2)) as PagingSource.LoadResult.Page<Int, Int>
        assertEquals(listOf(1, 2), refresh.data)
        assertNull(refresh.prevKey)
        assertEquals(2, refresh.nextKey)

        val append = source.load(append(refresh.nextKey!!, 2)) as PagingSource.LoadResult.Page<Int, Int>
        assertEquals(listOf(3, 4), append.data)
        assertEquals(0, append.prevKey)
        assertEquals(4, append.nextKey)

        val end = source.load(append(append.nextKey!!, 2)) as PagingSource.LoadResult.Page<Int, Int>
        assertEquals(listOf(5), end.data)
        assertNull(end.nextKey)

        val anchor = PagingState(
            pages = listOf(refresh),
            anchorPosition = 0,
            config = LibraryPaging.config,
            leadingPlaceholderCount = 0,
        )
        assertEquals(0, source.getRefreshKey(anchor))
    }

    @Test
    fun invalidatedSourceReturnsInvalid() = runTest {
        val source = libraryListPagingSource(listOf("a"))
        source.invalidate()
        assertTrue(source.invalid)
        val result = source.load(refresh(null, 1))
        assertTrue(result is PagingSource.LoadResult.Invalid<*, *>)
    }

    @Test
    fun loadErrorIsReported() = runTest {
        val source = LibraryCursorPagingSource<String> { _, _ -> error("disk") }
        val result = source.load(refresh(null, 1))
        assertTrue(result is PagingSource.LoadResult.Error<*, *>)
    }

    @Test
    fun cursorPageHonorsOffset() = runTest {
        val source = LibraryCursorPagingSource<String> { cursor, limit ->
            val rows = listOf("a", "b", "c")
            val offset = cursor?.value?.toIntOrNull() ?: 0
            val slice = rows.drop(offset).take(limit)
            val next = if (offset + slice.size < rows.size) PageCursor((offset + slice.size).toString()) else null
            Page(slice, next)
        }
        val page = source.load(refresh(null, 1)) as PagingSource.LoadResult.Page<Int, String>
        assertEquals(listOf("a"), page.data)
        val next = source.load(append(page.nextKey!!, 2)) as PagingSource.LoadResult.Page<Int, String>
        assertEquals(listOf("b", "c"), next.data)
        assertNull(next.nextKey)
    }

    @Test
    fun pagedSongsMatchTheCursorQueryAndRefreshAfterAScan() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            repository.replaceMediaStoreScan(listOf(draft(1, "Local")), "gen", 1L)
            repository.upsertTelegramTracks(listOf(remote("Remote")), 2L)
            val onDevice = repository.pagedSongs(LibraryQuery(filter = SourceFilter.OnDevice)).asSnapshot()
            assertEquals(listOf("Local"), onDevice.map { it.copy.title })
            assertEquals(
                onDevice.map { it.copy.id },
                repository.songIds(LibraryQuery(filter = SourceFilter.OnDevice)),
            )
            val ordered = repository.pagedSongs(LibraryQuery()) { rows ->
                rows.sortedByDescending { it.copy.title }
            }.asSnapshot()
            assertEquals(listOf("Remote", "Local"), ordered.map { it.copy.title })
            assertEquals(
                repository.songs(LibraryQuery(hideDuplicates = true), null, 10).items.map { it.copy.id },
                repository.pagedSongs(LibraryQuery(hideDuplicates = true)).asSnapshot().map { it.copy.id },
            )
            repository.replaceMediaStoreScan(listOf(draft(1, "Local"), draft(2, "Second")), "gen-2", 3L)
            assertEquals("gen-2", repository.readMeta(LibraryMetaKeys.MEDIASTORE_GENERATION))
            val refreshed = repository.pagedSongs(LibraryQuery()).asSnapshot()
            assertEquals(3, refreshed.size)
            assertEquals(refreshed.map { it.copy.id }, repository.songIds(LibraryQuery()))
        } finally {
            db.close()
        }
    }
}

private fun refresh(key: Int?, loadSize: Int) =
    PagingSource.LoadParams.Refresh<Int>(key = key, loadSize = loadSize, placeholdersEnabled = false)

private fun append(key: Int, loadSize: Int) =
    PagingSource.LoadParams.Append<Int>(key = key, loadSize = loadSize, placeholdersEnabled = false)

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

private fun remote(title: String) = TelegramAudio(
    chatId = 7,
    messageId = 1,
    fileId = 9,
    fileUniqueId = "remote-$title",
    title = title,
    performer = "Ada",
    durationSec = 180,
    size = 2_000,
    mimeType = "audio/mpeg",
    fileName = "$title.mp3",
)
