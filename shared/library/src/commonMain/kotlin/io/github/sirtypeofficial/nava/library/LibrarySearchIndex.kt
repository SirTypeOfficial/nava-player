// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.LibraryRow

/**
 * Folded keys for one library generation. A query scans these strings instead of
 * reading and folding every track again. Ranking matches the previous in-memory search:
 * title prefix, artist prefix, album prefix, then the same fields as a contains match.
 */
internal class LibrarySearchIndex(
    private val songs: List<IndexedSong>,
    private val albums: List<IndexedAlbum>,
    private val artists: List<IndexedArtist>,
) {
    fun query(folded: String, hideDuplicates: Boolean): LibrarySearch {
        if (folded.isEmpty()) return LibrarySearch(emptyList(), emptyList(), emptyList())
        val songs = this.songs.asSequence()
            .filter { !hideDuplicates || it.preferred }
            .mapNotNull { song ->
                val rank = songSearchRank(song.titleKey, song.artistKey, song.albumKey, folded)
                    ?: return@mapNotNull null
                RankedSong(rank, song.storedTitle, song.storedId, song.row)
            }
            .sortedWith(compareBy({ it.rank }, { it.storedTitle }, { it.storedId }))
            .map { it.row }
            .toList()
        val albums = this.albums.mapNotNull { album ->
            val rank = bestSearchRank(album.titleKey, album.artistKey, folded) ?: return@mapNotNull null
            rank to album.album
        }.sortedWith(compareBy({ it.first }, { it.second.title }, { it.second.id.value })).map { it.second }
        val artists = this.artists.mapNotNull { artist ->
            val rank = bestSearchRank(artist.nameKey, null, folded) ?: return@mapNotNull null
            rank to artist.artist
        }.sortedWith(compareBy({ it.first }, { it.second.name }, { it.second.id.value })).map { it.second }
        return LibrarySearch(songs, albums, artists)
    }
}

internal data class IndexedSong(
    val row: LibraryRow,
    val storedTitle: String,
    val storedId: String,
    val titleKey: String,
    val artistKey: String,
    val albumKey: String,
    val preferred: Boolean,
)

internal data class IndexedAlbum(
    val album: Album,
    val titleKey: String,
    val artistKey: String?,
)

internal data class IndexedArtist(
    val artist: Artist,
    val nameKey: String,
)

private data class RankedSong(
    val rank: Int,
    val storedTitle: String,
    val storedId: String,
    val row: LibraryRow,
)

/** Lower is a better match. Null when none of the folded fields contain [folded]. */
internal fun songSearchRank(titleKey: String, artistKey: String, albumKey: String, folded: String): Int? = when {
    titleKey.startsWith(folded) -> 0
    artistKey.startsWith(folded) -> 1
    albumKey.startsWith(folded) -> 2
    titleKey.contains(folded) -> 3
    artistKey.contains(folded) -> 4
    albumKey.contains(folded) -> 5
    else -> null
}

/** Title prefix, then the extra field's prefix, then contains. Same order the album and artist lists used. */
internal fun bestSearchRank(title: String, extra: String?, query: String): Int? {
    val scores = mutableListOf<Int>()
    if (title.isNotEmpty()) {
        when {
            title.startsWith(query) -> scores += 0
            title.contains(query) -> scores += 2
        }
    }
    if (!extra.isNullOrEmpty()) {
        when {
            extra.startsWith(query) -> scores += 1
            extra.contains(query) -> scores += 3
        }
    }
    return scores.minOrNull()
}
