// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.library.PlayStatsRepository
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.ArtistId
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.ui.components.JumpToNowPlayingButton
import io.github.sirtypeofficial.nava.ui.components.SortSheetButton
import io.github.sirtypeofficial.nava.ui.components.LIST_PAGE_HEADER_ITEMS
import io.github.sirtypeofficial.nava.ui.components.ListPage
import io.github.sirtypeofficial.nava.ui.components.LocalPlayingArt
import io.github.sirtypeofficial.nava.ui.components.SkeletonLines
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import io.github.sirtypeofficial.nava.ui.components.TrackMenuButton
import io.github.sirtypeofficial.nava.ui.components.listContentIndex
import io.github.sirtypeofficial.nava.ui.playlist.rememberLibraryTrackOpen
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.components.navaItemPlacement
import io.github.sirtypeofficial.nava.ui.components.toSongSwipe
import io.github.sirtypeofficial.nava.ui.components.trackSourceLabel
import io.github.sirtypeofficial.nava.ui.components.songActionReporter
import io.github.sirtypeofficial.nava.ui.format.isolate
import org.koin.core.context.GlobalContext

@Composable
fun AlbumRoute(
    albumId: String,
    onBack: () -> Unit,
    onArtist: (String) -> Unit,
) {
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel(key = "album-$albumId") {
        AlbumDetailViewModel(
            AlbumId(albumId),
            koin.get(),
            koin.get(),
            koin.get(),
            koin.get<PlayStatsRepository>().observeStats(),
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreen(
        state,
        onBack,
        onArtist,
        viewModel::playFrom,
        { viewModel.playAll(true) },
        viewModel::playNextAt,
        viewModel::addToQueueAt,
        onSort = viewModel::setSort,
    )
}

@Composable
fun AlbumScreen(
    state: AlbumUiState,
    onBack: () -> Unit,
    onArtist: (String) -> Unit,
    onPlayFrom: (Int) -> Unit,
    onShuffle: () -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
    onSort: (SongSort) -> Unit = {},
) {
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val (playNext, addToQueue) = songActionReporter(report, onPlayNext, onAddToQueue)
        AlbumBody(state, onBack, onArtist, onPlayFrom, onShuffle, playNext, addToQueue, onSort)
    }
}

@Composable
private fun AlbumBody(
    state: AlbumUiState,
    onBack: () -> Unit,
    onArtist: (String) -> Unit,
    onPlayFrom: (Int) -> Unit,
    onShuffle: () -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
    onSort: (SongSort) -> Unit,
) {
    val playLabel = stringResource(R.string.album_play_cd, state.title)
    val title = creditLabel(state.title, stringResource(R.string.credits_unknown), stringResource(R.string.unknown_album))
    val artist = state.artistName?.let {
        creditLabel(it, stringResource(R.string.credits_unknown), stringResource(R.string.unknown_artist))
    }
    val ready = !state.loading && !state.missing
    val listState = rememberLazyListState()
    val playingId = LocalPlayingArt.current.copyId
    val contentIndex = state.tracks.indexOfFirst { it.copy.id.value == playingId }
    val target = if (contentIndex < 0) null else listContentIndex(contentIndex)
    ListPage(
        title = title,
        onBack = onBack,
        subtitle = if (ready) pluralStringResource(R.plurals.song_count, state.tracks.size, state.tracks.size) else null,
        albumId = state.mediaStoreAlbumId,
        playEnabled = state.tracks.isNotEmpty(),
        playDescription = playLabel,
        onPlay = if (ready) {
            { onPlayFrom(0) }
        } else {
            null
        },
        onShuffle = if (ready) onShuffle else null,
        labels = state.tracks.map { it.copy.title },
        listState = listState,
        actions = {
            SortSheetButton(
                sort = (state.sort ?: SongSort()).toListSort(),
                onSort = { onSort(it.toSongSort()) },
            )
        },
        headerExtras = {
            if (ready && !artist.isNullOrBlank()) {
                val artistId = state.artistId
                if (artistId == null) {
                    Text(
                        text = isolate(artist),
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                    )
                } else {
                    TextButton(onClick = { onArtist(artistId) }) {
                        Text(
                            text = isolate(artist),
                            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                        )
                    }
                }
            }
        },
        overlay = {
            if (ready) {
                JumpToNowPlayingButton(
                    listState = listState,
                    targetIndex = target,
                    itemCount = { state.tracks.size + LIST_PAGE_HEADER_ITEMS },
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        },
    ) {
        when {
            state.loading -> item(key = "loading", contentType = "loading") {
                SkeletonLines(modifier = Modifier.fillMaxWidth())
            }
            state.missing -> item(key = "missing", contentType = "missing") {
                StatusMessage(
                    title = stringResource(R.string.album_missing),
                    body = stringResource(R.string.album_missing_hint),
                    icon = Icons.Filled.Error,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            else -> itemsIndexed(
                state.tracks,
                key = { _, row -> row.copy.id.value },
                contentType = { _, _ -> "song" },
            ) { index, row ->
                val openSong = rememberLibraryTrackOpen(
                    row = row,
                    onPlayNext = { onPlayNext(index) },
                    onAddToQueue = { onAddToQueue(index) },
                )
                TrackRow(
                    modifier = navaItemPlacement(),
                    selected = row.copy.id.value == playingId,
                    title = row.copy.title.ifBlank { stringResource(R.string.unknown_title) },
                    artist = creditLabel(
                        row.copy.artists.joinToString(),
                        stringResource(R.string.credits_unknown),
                        stringResource(R.string.unknown_artist),
                    ),
                    durationMs = row.copy.durationMs,
                    trackNumber = index + 1,
                    albumId = row.mediaStoreAlbumId,
                    mediaStoreId = row.mediaStoreId,
                    sourceLabel = trackSourceLabel(row.copy.source, row.documentUri),
                    onClick = { onPlayFrom(index) },
                    onLongClick = openSong,
                    trailing = { TrackMenuButton(openSong) },
                    swipe = row.toSongSwipe(),
                )
            }
        }
    }
}

@Composable
fun ArtistRoute(
    artistId: String,
    onBack: () -> Unit,
    onAlbum: (String) -> Unit,
) {
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel(key = "artist-$artistId") {
        ArtistDetailViewModel(
            ArtistId(artistId),
            koin.get(),
            koin.get(),
            koin.get(),
            koin.get<PlayStatsRepository>().observeStats(),
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    ArtistScreen(
        state,
        onBack,
        onAlbum,
        viewModel::playFrom,
        { viewModel.playAll(true) },
        viewModel::playNextAt,
        viewModel::addToQueueAt,
        onSort = viewModel::setSort,
    )
}

@Composable
fun ArtistScreen(
    state: ArtistUiState,
    onBack: () -> Unit,
    onAlbum: (String) -> Unit,
    onPlayFrom: (Int) -> Unit,
    onShuffle: () -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
    onSort: (SongSort) -> Unit = {},
) {
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val (playNext, addToQueue) = songActionReporter(report, onPlayNext, onAddToQueue)
        ArtistBody(state, onBack, onAlbum, onPlayFrom, onShuffle, playNext, addToQueue, onSort)
    }
}

@Composable
private fun ArtistBody(
    state: ArtistUiState,
    onBack: () -> Unit,
    onAlbum: (String) -> Unit,
    onPlayFrom: (Int) -> Unit,
    onShuffle: () -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
    onSort: (SongSort) -> Unit,
) {
    val playLabel = stringResource(R.string.artist_play_all_cd, state.name)
    val title = creditLabel(state.name, stringResource(R.string.credits_unknown), stringResource(R.string.unknown_artist))
    val ready = !state.loading && !state.missing
    val coverAlbum = state.albums.firstOrNull()?.mediaStoreAlbumId
        ?: state.tracks.firstOrNull()?.mediaStoreAlbumId
    val listState = rememberLazyListState()
    val playingId = LocalPlayingArt.current.copyId
    val trackIndex = state.tracks.indexOfFirst { it.copy.id.value == playingId }
    val target = if (trackIndex < 0) null else listContentIndex(state.albums.size + trackIndex)
    val labels = buildList {
        state.albums.forEach { add(it.title) }
        state.tracks.forEach { add(it.copy.title) }
    }
    ListPage(
        title = title,
        onBack = onBack,
        albumId = coverAlbum,
        playEnabled = state.tracks.isNotEmpty(),
        playDescription = playLabel,
        onPlay = if (ready) {
            { onPlayFrom(0) }
        } else {
            null
        },
        onShuffle = if (ready) onShuffle else null,
        labels = if (ready) labels else emptyList(),
        listState = listState,
        actions = {
            SortSheetButton(
                sort = (state.sort ?: SongSort()).toListSort(),
                onSort = { onSort(it.toSongSort()) },
            )
        },
        overlay = {
            if (ready) {
                JumpToNowPlayingButton(
                    listState = listState,
                    targetIndex = target,
                    itemCount = { state.albums.size + state.tracks.size + LIST_PAGE_HEADER_ITEMS },
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        },
    ) {
        when {
            state.loading -> item(key = "loading", contentType = "loading") {
                SkeletonLines(modifier = Modifier.fillMaxWidth())
            }
            state.missing -> item(key = "missing", contentType = "missing") {
                StatusMessage(
                    title = stringResource(R.string.artist_missing),
                    body = stringResource(R.string.artist_missing_hint),
                    icon = Icons.Filled.Error,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            else -> {
                items(state.albums.size, key = { index -> "album-${state.albums[index].id.value}" }) { index ->
                    val album = state.albums[index]
                    TrackRow(
                        modifier = navaItemPlacement(),
                        title = creditLabel(album.title, stringResource(R.string.credits_unknown), stringResource(R.string.unknown_album)),
                        artist = pluralStringResource(R.plurals.song_count, album.trackCount, album.trackCount),
                        durationMs = null,
                        albumId = album.mediaStoreAlbumId,
                        onClick = { onAlbum(album.id.value) },
                    )
                }
                itemsIndexed(
                    state.tracks,
                    key = { _, row -> row.copy.id.value },
                    contentType = { _, _ -> "song" },
                ) { index, row ->
                    val openSong = rememberLibraryTrackOpen(
                        row = row,
                        onPlayNext = { onPlayNext(index) },
                        onAddToQueue = { onAddToQueue(index) },
                    )
                    TrackRow(
                        modifier = navaItemPlacement(),
                        selected = row.copy.id.value == playingId,
                        title = row.copy.title.ifBlank { stringResource(R.string.unknown_title) },
                        artist = creditLabel(
                            row.copy.artists.joinToString(),
                            stringResource(R.string.credits_unknown),
                            stringResource(R.string.unknown_artist),
                        ),
                        durationMs = row.copy.durationMs,
                        albumId = row.mediaStoreAlbumId,
                        mediaStoreId = row.mediaStoreId,
                        sourceLabel = trackSourceLabel(row.copy.source, row.documentUri),
                        onClick = { onPlayFrom(index) },
                        onLongClick = openSong,
                        trailing = { TrackMenuButton(openSong) },
                        swipe = row.toSongSwipe(),
                    )
                }
            }
        }
    }
}
