// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.library.ClusterPlayStat
import io.github.sirtypeofficial.nava.library.ListSort
import io.github.sirtypeofficial.nava.library.PlaylistTrack
import io.github.sirtypeofficial.nava.library.SmartPlaylistRow
import io.github.sirtypeofficial.nava.library.SortableTrack
import io.github.sirtypeofficial.nava.library.TrackCollator
import io.github.sirtypeofficial.nava.library.sortTracks
import io.github.sirtypeofficial.nava.library.UserPlaylist
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.settings.SongSortField
import io.github.sirtypeofficial.nava.ui.playback.songPlayStat
import io.github.sirtypeofficial.nava.ui.playlist.PlaylistSongUi

fun SongSort.toListSort(): ListSort = ListSort(
    field = io.github.sirtypeofficial.nava.library.ListSortField.valueOf(field.name),
    descending = descending,
)

fun ListSort.toSongSort(): SongSort = SongSort(
    field = SongSortField.valueOf(field.name),
    descending = descending,
)

internal fun LibraryRow.toSortable(stats: Map<String, ClusterPlayStat> = emptyMap()): SortableTrack {
    val stat = songPlayStat(this, stats)
    return SortableTrack(
        id = copy.id.value,
        title = copy.title,
        artist = copy.artists.joinToString(),
        album = copy.album.orEmpty(),
        dateAddedMs = copy.addedAtEpochMs,
        durationMs = copy.durationMs,
        fileName = songFileName(this),
        folder = songFolder(this),
        playCount = stat?.playCount?.toLong(),
        lastPlayedAtMs = stat?.lastPlayedAtMs,
    )
}

internal fun <T> orderByTracks(
    items: List<T>,
    sort: ListSort,
    collator: TrackCollator,
    track: (T) -> SortableTrack,
): List<T> {
    if (items.size < 2) return items
    val tracks = items.map(track)
    val ordered = sortTracks(tracks, sort, collator)
    val byId = LinkedHashMap<String, T>(items.size)
    items.forEachIndexed { index, item -> byId.putIfAbsent(tracks[index].id, item) }
    return ordered.map { byId.getValue(it.id) }
}

internal fun sortAlbums(albums: List<Album>, sort: ListSort, collator: TrackCollator): List<Album> =
    orderByTracks(albums, sort, collator) { album ->
        SortableTrack(
            id = album.id.value,
            title = album.title,
            artist = album.artistName.orEmpty(),
            album = album.title,
            fileName = album.title,
            playCount = album.trackCount.toLong(),
        )
    }

internal fun sortArtists(artists: List<Artist>, sort: ListSort, collator: TrackCollator): List<Artist> =
    orderByTracks(artists, sort, collator) { artist ->
        SortableTrack(
            id = artist.id.value,
            title = artist.name,
            artist = artist.name,
            fileName = artist.name,
            playCount = artist.trackCount.toLong(),
        )
    }

internal fun sortLibraryFolders(
    folders: List<LibraryFolder>,
    sort: ListSort,
    collator: TrackCollator,
): List<LibraryFolder> = orderByTracks(folders, sort, collator) { folder ->
    SortableTrack(
        id = folder.path,
        title = folder.name,
        dateAddedMs = folder.newestAddedMs,
        fileName = folder.name,
        folder = folder.path,
        playCount = folder.songCount.toLong(),
    )
}

internal fun sortUserPlaylists(
    playlists: List<UserPlaylist>,
    sort: ListSort,
    collator: TrackCollator,
): List<UserPlaylist> = orderByTracks(playlists, sort, collator) { playlist ->
    SortableTrack(
        id = playlist.id.value,
        title = playlist.name,
        dateAddedMs = playlist.createdAtMs,
        fileName = playlist.name,
        playCount = playlist.entryCount.toLong(),
    )
}

internal fun PlaylistTrack.toSortable(fact: SortableTrack?): SortableTrack {
    val titleText = title.orEmpty().ifBlank { fact?.title.orEmpty() }
    return SortableTrack(
        id = copyId.value,
        title = titleText,
        artist = fact?.artist.orEmpty(),
        album = fact?.album.orEmpty(),
        dateAddedMs = fact?.dateAddedMs ?: 0L,
        durationMs = durationMs ?: fact?.durationMs ?: 0L,
        fileName = fact?.fileName?.ifBlank { titleText } ?: titleText,
        folder = fact?.folder.orEmpty(),
        playCount = fact?.playCount,
        lastPlayedAtMs = fact?.lastPlayedAtMs,
    )
}

internal fun SmartPlaylistRow.toSortable(fact: SortableTrack?): SortableTrack = SortableTrack(
    id = copyId,
    title = title.ifBlank { fact?.title.orEmpty() },
    artist = fact?.artist.orEmpty(),
    album = fact?.album.orEmpty(),
    dateAddedMs = addedAtMs,
    durationMs = fact?.durationMs ?: 0L,
    fileName = fact?.fileName?.ifBlank { title } ?: title,
    folder = fact?.folder.orEmpty(),
    playCount = playCount.toLong(),
    lastPlayedAtMs = lastPlayedAtMs ?: fact?.lastPlayedAtMs,
)

internal fun PlaylistSongUi.toSortable(fact: SortableTrack?): SortableTrack = SortableTrack(
    id = copyId,
    title = title.ifBlank { fact?.title.orEmpty() },
    artist = fact?.artist.orEmpty(),
    album = fact?.album.orEmpty(),
    dateAddedMs = fact?.dateAddedMs ?: 0L,
    durationMs = durationMs ?: fact?.durationMs ?: 0L,
    fileName = fact?.fileName?.ifBlank { title } ?: title,
    folder = fact?.folder.orEmpty(),
    playCount = fact?.playCount,
    lastPlayedAtMs = fact?.lastPlayedAtMs,
)
