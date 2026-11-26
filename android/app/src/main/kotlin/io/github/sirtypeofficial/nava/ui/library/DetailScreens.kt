// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaRadius
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.ArtistId
import io.github.sirtypeofficial.nava.ui.components.AdaptiveHeader
import io.github.sirtypeofficial.nava.ui.components.JumpToNowPlayingButton
import io.github.sirtypeofficial.nava.ui.components.LocalPlayingArt
import io.github.sirtypeofficial.nava.ui.components.AlbumArt
import io.github.sirtypeofficial.nava.ui.components.DetailTopBar
import io.github.sirtypeofficial.nava.ui.components.RoundPlayShuffle
import io.github.sirtypeofficial.nava.ui.components.SkeletonLines
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import io.github.sirtypeofficial.nava.ui.components.TrackMenuButton
import io.github.sirtypeofficial.nava.ui.playlist.rememberLibraryTrackOpen
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.navaItemPlacement
import io.github.sirtypeofficial.nava.ui.components.toSongSwipe
import io.github.sirtypeofficial.nava.ui.components.trackSourceLabel
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.components.detailTitleVisible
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
        AlbumDetailViewModel(AlbumId(albumId), koin.get(), koin.get(), koin.get())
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
) {
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val (playNext, addToQueue) = songActionReporter(report, onPlayNext, onAddToQueue)
        AlbumBody(state, onBack, onArtist, onPlayFrom, onShuffle, playNext, addToQueue)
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
) {
    val playLabel = stringResource(R.string.album_play_cd, state.title)
    val title = isolate(
        creditLabel(state.title, stringResource(R.string.credits_unknown), stringResource(R.string.unknown_album)),
    )
    val listState = rememberLazyListState()
    val showingList = !state.loading && !state.missing
    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(
            title = title,
            showTitle = detailTitleVisible(listState, showingList),
            onBack = onBack,
        )
        when {
            state.loading -> SkeletonLines(modifier = Modifier.fillMaxSize())
            state.missing -> StatusMessage(
                title = stringResource(R.string.album_missing),
                body = stringResource(R.string.album_missing_hint),
                icon = Icons.Filled.Error,
                modifier = Modifier.fillMaxSize(),
            )
            else -> Box(Modifier.fillMaxSize()) {
                val playingId = LocalPlayingArt.current.copyId
                val contentIndex = state.tracks.indexOfFirst { it.copy.id.value == playingId }
                val target = if (contentIndex < 0) null else songIndexWithHeaders(contentIndex) { it == 0 }
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                item(key = "header", contentType = "header") {
                    AdaptiveHeader(albumId = state.mediaStoreAlbumId) {
                        AlbumArt(
                            albumId = state.mediaStoreAlbumId,
                            modifier = Modifier.size(200.dp),
                            corner = NavaRadius.small,
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Content),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val artist = state.artistName?.let {
                            creditLabel(it, stringResource(R.string.credits_unknown), stringResource(R.string.unknown_artist))
                        }
                        if (!artist.isNullOrBlank()) {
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
                        Text(
                            text = pluralStringResource(R.plurals.song_count, state.tracks.size, state.tracks.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        RoundPlayShuffle(
                            enabled = state.tracks.isNotEmpty(),
                            playDescription = playLabel,
                            onPlay = { onPlayFrom(0) },
                            onShuffle = onShuffle,
                        )
                    }
                }
                itemsIndexed(state.tracks, key = { _, row -> row.copy.id.value }, contentType = { _, _ -> "song" }) { index, row ->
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
                JumpToNowPlayingButton(
                    listState = listState,
                    targetIndex = target,
                    itemCount = { state.tracks.size + 1 },
                    modifier = Modifier.align(Alignment.BottomEnd),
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
        ArtistDetailViewModel(ArtistId(artistId), koin.get(), koin.get(), koin.get())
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
) {
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val (playNext, addToQueue) = songActionReporter(report, onPlayNext, onAddToQueue)
        ArtistBody(state, onBack, onAlbum, onPlayFrom, onShuffle, playNext, addToQueue)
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
) {
    val playLabel = stringResource(R.string.artist_play_all_cd, state.name)
    val title = isolate(
        creditLabel(state.name, stringResource(R.string.credits_unknown), stringResource(R.string.unknown_artist)),
    )
    val listState = rememberLazyListState()
    val showingList = !state.loading && !state.missing
    val coverAlbum = state.albums.firstOrNull()?.mediaStoreAlbumId
        ?: state.tracks.firstOrNull()?.mediaStoreAlbumId
    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(
            title = title,
            showTitle = detailTitleVisible(listState, showingList),
            onBack = onBack,
        )
        when {
            state.loading -> SkeletonLines(modifier = Modifier.fillMaxSize())
            state.missing -> StatusMessage(
                title = stringResource(R.string.artist_missing),
                body = stringResource(R.string.artist_missing_hint),
                icon = Icons.Filled.Error,
                modifier = Modifier.fillMaxSize(),
            )
            else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                item(key = "header", contentType = "header") {
                    AdaptiveHeader(albumId = coverAlbum) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Content),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        RoundPlayShuffle(
                            enabled = state.tracks.isNotEmpty(),
                            playDescription = playLabel,
                            onPlay = { onPlayFrom(0) },
                            onShuffle = onShuffle,
                        )
                    }
                }
                if (state.albums.isNotEmpty()) {
                    item(key = "albums-label", contentType = "label") {
                        Text(
                            text = stringResource(R.string.section_albums),
                            modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    item(key = "albums", contentType = "albums") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = NavaSpacing.lg),
                            horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
                        ) {
                            items(state.albums, key = { it.id.value }, contentType = { "album" }) { album ->
                                Column(
                                    modifier = Modifier
                                        .width(140.dp)
                                        .clickable(role = Role.Button) { onAlbum(album.id.value) },
                                    verticalArrangement = Arrangement.spacedBy(NavaSpacing.xs),
                                ) {
                                    AlbumArt(
                                        albumId = album.mediaStoreAlbumId,
                                        modifier = Modifier.size(140.dp),
                                        corner = NavaRadius.small,
                                    )
                                    Text(
                                        text = isolate(
                                            creditLabel(
                                                album.title,
                                                stringResource(R.string.credits_unknown),
                                                stringResource(R.string.unknown_album),
                                            ),
                                        ),
                                        style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "songs-label", contentType = "label") {
                    Text(
                        text = stringResource(R.string.section_songs),
                        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                itemsIndexed(state.tracks, key = { _, row -> row.copy.id.value }, contentType = { _, _ -> "song" }) { index, row ->
                    val openSong = rememberLibraryTrackOpen(
                        row = row,
                        onPlayNext = { onPlayNext(index) },
                        onAddToQueue = { onAddToQueue(index) },
                    )
                    TrackRow(
                        modifier = navaItemPlacement(),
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
