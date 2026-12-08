// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import androidx.paging.PagingSource
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.LibraryRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class SearchRepositoryTest {
    @Test
    fun foldedSearchIsCaseInsensitiveAndRanksPrefixBeforeInfix() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            repository.replaceMediaStoreScan(
                drafts = listOf(
                    draft(1, title = "\u0643\u062A\u0627\u0628 \u0634\u0639\u0631", album = "\u0643\u062A\u0627\u0628", albumId = 11),
                    draft(2, title = "\u0634\u0639\u0631 \u0643\u062A\u0627\u0628", album = "Other", albumId = 12),
                    draft(3, title = "Night", album = "Night", albumId = 13),
                    draft(4, title = "\u0645\u0648\u0632\u064A\u06A9", album = "Pop"),
                ),
                generation = "gen",
                nowEpochMs = 20,
            )
            val found = repository.search("\u06A9\u062A\u0627\u0628", hideDuplicates = false)
            assertEquals(listOf("ms:external:1", "ms:external:2"), found.songs.map { it.copy.id.value })
            assertEquals(11L, found.songs.first().mediaStoreAlbumId)
            assertEquals(listOf("\u06A9\u062A\u0627\u0628"), found.albums.map { it.title })
            val night = repository.search("NIGHT", hideDuplicates = false)
            assertEquals(listOf("Night"), night.songs.map { it.copy.title })
            val yeh = repository.search("\u0645\u0648\u0632\u06CC\u06A9", hideDuplicates = false)
            assertEquals(listOf("\u0645\u0648\u0632\u06CC\u06A9"), yeh.songs.map { it.copy.title })
        } finally {
            db.close()
        }
    }

    @Test
    fun junkTagsStayStoredButDisplayAndSearchUseTheSong() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val junkTitle = "Night [BargMusic18.Com - BargMusic.Com]"
            repository.replaceMediaStoreScan(
                drafts = listOf(
                    draft(1, title = junkTitle, artist = "Ada |@musicstar2|", album = "Hits :::Myteh-Song.biz::"),
                    draft(
                        2,
                        title = ":::Myteh-Song.biz::",
                        artist = "@AHNGE_SISTEMI تلگرام",
                        album = "[BargMusic18.Com - BargMusic.Com]",
                        path = "/Music/Sara - Dawn.mp3",
                    ),
                ),
                generation = "gen",
                nowEpochMs = 20,
            )
            val stored = db.libraryDao().track("ms:external:1")
            assertEquals(junkTitle, stored?.title)
            assertEquals("Ada |@musicstar2|", stored?.artistDisplay)
            val songs = repository.songs(LibraryQuery(), null, 10).items.associateBy { it.copy.id.value }
            assertEquals("Night", songs.getValue("ms:external:1").copy.title)
            assertEquals(listOf("Ada"), songs.getValue("ms:external:1").copy.artists)
            assertEquals("Hits", songs.getValue("ms:external:1").copy.album)
            assertEquals("Dawn", songs.getValue("ms:external:2").copy.title)
            assertEquals(listOf("Sara"), songs.getValue("ms:external:2").copy.artists)
            assertEquals(emptyList(), repository.search("BargMusic", hideDuplicates = false).songs)
            assertEquals(listOf("Night"), repository.search("night", hideDuplicates = false).songs.map { it.copy.title })
            assertEquals(listOf("Dawn"), repository.search("dawn", hideDuplicates = false).songs.map { it.copy.title })
        } finally {
            db.close()
        }
    }

    @Test
    fun hideDuplicatesKeepsOneCopyOfTheSameSong() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            repository.replaceMediaStoreScan(
                drafts = listOf(
                    draft(1, title = "Same", artist = "Ada", duration = 180_000),
                    draft(2, title = "Same", artist = "Ada", duration = 180_500),
                ),
                generation = "gen",
                nowEpochMs = 20,
            )
            val rows = repository.observeSongs().first()
            assertEquals(2, rows.size)
            assertEquals(1, rows.count { it.isPreferred })
            val hidden = repository.search("same", hideDuplicates = true)
            val shown = repository.search("same", hideDuplicates = false)
            assertEquals(1, hidden.songs.size)
            assertEquals(2, shown.songs.size)
            assertEquals(true, hidden.songs.single().isPreferred)
        } finally {
            db.close()
        }
    }

    @Test
    fun searchPagesPastTheOldCapAndKeepsRankOrder() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val prefix = (1..50).map { "Hit ${it.toString().padStart(2, '0')}" }
            val infix = (1..70).map { "Song hit ${it.toString().padStart(2, '0')}" }
            repository.replaceMediaStoreScan(
                drafts = (prefix + infix).mapIndexed { index, title -> draft(index.toLong() + 1, title) },
                generation = "gen",
                nowEpochMs = 20,
            )
            val songs = repository.search("hit", hideDuplicates = false).songs
            assertEquals(120, songs.size)
            assertEquals("Hit 01", songs.first().copy.title)
            val source = libraryListPagingSource(songs)
            val first = source.load(refresh(40)) as PagingSource.LoadResult.Page<Int, LibraryRow>
            assertEquals(40, first.data.size)
            assertEquals("Hit 01", first.data.first().copy.title)
            val second = source.load(append(first.nextKey!!, 40)) as PagingSource.LoadResult.Page<Int, LibraryRow>
            assertEquals("Hit 41", second.data.first().copy.title)
            assertEquals("Song hit 01", second.data[10].copy.title)
            assertEquals("Song hit 51", songs[100].copy.title)
        } finally {
            db.close()
        }
    }

    @Test
    fun emojiAndMarkupTitlesMatchTheirWords() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            repository.replaceMediaStoreScan(
                drafts = listOf(
                    draft(
                        1,
                        title = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67 Family \uD83C\uDF35",
                        artist = "Ada",
                        path = "/Music/h07_emoji_zwj.mp3",
                    ),
                    draft(
                        2,
                        title = "<b>Bold</b> &amp; \"quotes\" 'x' %s %n {0} \${x}",
                        artist = "Bob",
                        path = "/Music/h16_markup.mp3",
                    ),
                ),
                generation = "gen",
                nowEpochMs = 20,
            )
            val family = repository.search("Family", hideDuplicates = false)
            assertEquals(
                listOf("\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67 Family \uD83C\uDF35"),
                family.songs.map { it.copy.title },
            )
            val bold = repository.search("Bold", hideDuplicates = false)
            assertEquals(
                listOf("<b>Bold</b> &amp; \"quotes\" 'x' %s %n {0} \${x}"),
                bold.songs.map { it.copy.title },
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun foldedIndexIsBuiltOnceUntilTheLibraryChanges() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            repository.replaceMediaStoreScan(
                drafts = listOf(draft(1, "Hit")),
                generation = "gen",
                nowEpochMs = 20,
            )
            assertEquals(0, repository.searchIndexBuilds)
            repository.search("hit", hideDuplicates = false)
            repository.search("hi", hideDuplicates = false)
            assertEquals(1, repository.searchIndexBuilds)
            assertEquals(listOf("Hit"), repository.search("hit", hideDuplicates = false).songs.map { it.copy.title })
            repository.replaceMediaStoreScan(
                drafts = listOf(draft(1, "Hit"), draft(2, "Other")),
                generation = "gen-2",
                nowEpochMs = 21,
            )
            repository.search("other", hideDuplicates = false)
            assertEquals(2, repository.searchIndexBuilds)
        } finally {
            db.close()
        }
    }
}

private fun refresh(loadSize: Int) =
    PagingSource.LoadParams.Refresh<Int>(key = null, loadSize = loadSize, placeholdersEnabled = false)

private fun append(key: Int, loadSize: Int) =
    PagingSource.LoadParams.Append<Int>(key = key, loadSize = loadSize, placeholdersEnabled = false)

private fun draft(
    id: Long,
    title: String,
    artist: String = "Ada",
    album: String = "Ones",
    duration: Long = 60_000,
    albumId: Long? = null,
    path: String? = null,
) = LocalCopyDraft(
    volumeName = "external",
    mediaStoreId = id,
    title = title,
    artist = artist,
    album = album,
    durationMs = duration,
    bitrateBps = 128_000,
    codec = AudioCodec.Mp3,
    lossless = false,
    sizeBytes = 1_000,
    displayPath = path ?: "/Music/$title.mp3",
    mtimeEpochMs = 5,
    relativeFolder = "/Music",
    mediaStoreAlbumId = albumId,
)
