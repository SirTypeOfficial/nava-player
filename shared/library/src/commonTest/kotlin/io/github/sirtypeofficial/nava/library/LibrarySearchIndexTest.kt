// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.model.AccountId
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.model.TrackCopy
import kotlin.system.measureNanoTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LibrarySearchIndexTest {
    @Test
    fun prefixRanksBeforeContains() {
        assertEquals(0, songSearchRank("hit", "ada", "ones", "hit"))
        assertEquals(3, songSearchRank("song hit", "ada", "ones", "hit"))
        assertEquals(1, songSearchRank("song", "hit", "ones", "hit"))
        assertEquals(2, songSearchRank("song", "ada", "hit", "hit"))
        assertNull(songSearchRank("song", "ada", "ones", "zzz"))
    }

    @Test
    fun albumRankPrefersTheTitlePrefix() {
        assertEquals(0, bestSearchRank("night", "ada", "night"))
        assertEquals(1, bestSearchRank("ones", "night", "night"))
        assertEquals(2, bestSearchRank("midnight", "ada", "night"))
        assertNull(bestSearchRank("ones", "ada", "zzz"))
    }

    @Test
    fun queryKeepsRankOrderAndCanHideTheDuplicate() {
        val index = LibrarySearchIndex(
            songs = listOf(
                song("2", "Song hit", titleKey = "song hit"),
                song("1", "Hit", titleKey = "hit"),
                song("3", "Other", titleKey = "other", preferred = false),
            ),
            albums = listOf(
                IndexedAlbum(
                    album = Album(AlbumId("a"), "Hit", null, null, null, 1),
                    titleKey = "hit",
                    artistKey = null,
                ),
            ),
            artists = emptyList(),
        )
        val found = index.query("hit", hideDuplicates = true)
        assertEquals(listOf("1", "2"), found.songs.map { it.copy.id.value })
        assertEquals(listOf("Hit"), found.albums.map { it.title })
        assertEquals(emptyList(), index.query("other", hideDuplicates = true).songs)
        assertEquals(listOf("3"), index.query("other", hideDuplicates = false).songs.map { it.copy.id.value })
    }

    @Test
    fun fiveThousandSongQueryMedianStaysUnderFiftyMilliseconds() {
        val songs = List(5_000) { index ->
            song(index.toString(), "Song $index", titleKey = "song $index")
        }
        val index = LibrarySearchIndex(songs, emptyList(), emptyList())
        repeat(3) { index.query("song", hideDuplicates = false) }
        val samples = LongArray(9) {
            measureNanoTime { index.query("song", hideDuplicates = false) }
        }
        samples.sort()
        val medianMs = samples[samples.size / 2] / 1_000_000.0
        println("NavaSearch medianMs=$medianMs")
        assertTrue(medianMs <= 50.0, "median ${medianMs}ms")
    }
}

private fun song(
    id: String,
    title: String,
    titleKey: String,
    preferred: Boolean = true,
) = IndexedSong(
    row = LibraryRow(
        copy = TrackCopy(
            id = CopyId(id),
            source = SourceKind.MediaStore,
            accountScope = AccountId("device"),
            title = title,
            artists = emptyList(),
            album = null,
            durationMs = 1,
            bitrateBps = null,
            codec = AudioCodec.Mp3,
            lossless = false,
            sizeBytes = 1,
            artwork = null,
            clusterId = null,
            addedAtEpochMs = 0,
        ),
        locatorSummary = "",
        clusterSize = 1,
        isPreferred = preferred,
    ),
    storedTitle = title,
    storedId = id,
    titleKey = titleKey,
    artistKey = "",
    albumKey = "",
    preferred = preferred,
)
