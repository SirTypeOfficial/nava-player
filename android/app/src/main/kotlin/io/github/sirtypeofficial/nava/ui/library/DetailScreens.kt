// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.ArtistId
import io.github.sirtypeofficial.nava.ui.components.AlbumArt
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import io.github.sirtypeofficial.nava.ui.playlist.LibrarySongMenu
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.trackSourceLabel
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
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
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
) {
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val (playNext, addToQueue) = songActionReporter(report, onPlayNext, onAddToQueue)
        AlbumBody(state, onBack, onArtist, onPlayFrom, playNext, addToQueue)
    }
}

@Composable
private fun AlbumBody(
    state: AlbumUiState,
    onBack: () -> Unit,
    onArtist: (String) -> Unit,
    onPlayFrom: (Int) -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
) {
    val playLabel = stringResource(R.string.album_play_cd, state.title)
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = isolate(state.title.ifBlank { stringResource(R.string.unknown_title) }),
                    style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Content),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
        )
        when {
            state.loading -> StatusMessage(
                title = stringResource(R.string.state_loading_title),
                body = stringResource(R.string.state_loading_body),
                icon = Icons.Filled.Album,
                modifier = Modifier.fillMaxSize(),
                loading = true,
            )
            state.missing -> StatusMessage(
                title = stringResource(R.string.album_missing),
                body = stringResource(R.string.album_missing_hint),
                icon = Icons.Filled.Error,
                modifier = Modifier.fillMaxSize(),
            )
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                item(key = "header", contentType = "header") {
                    Column(
                        modifier = Modifier.padding(NavaSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(NavaSpacing.sm),
                    ) {
                        AlbumArt(
                            albumId = state.mediaStoreAlbumId,
                            modifier = Modifier.width(160.dp).heightIn(min = 160.dp),
                        )
                        val artist = state.artistName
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
                        Button(
                            onClick = { onPlayFrom(0) },
                            enabled = state.tracks.isNotEmpty(),
                            modifier = Modifier
                                .heightIn(min = NavaSpacing.touch)
                                .semantics { contentDescription = playLabel },
                        ) {
                            Text(stringResource(R.string.album_play))
                        }
                    }
                }
                itemsIndexed(state.tracks, key = { _, row -> row.copy.id.value }, contentType = { _, _ -> "song" }) { index, row ->
                    TrackRow(
                        title = row.copy.title.ifBlank { stringResource(R.string.unknown_title) },
                        artist = row.copy.artists.joinToString().ifBlank { stringResource(R.string.unknown_artist) },
                        durationMs = row.copy.durationMs,
                        trackNumber = index + 1,
                        albumId = row.mediaStoreAlbumId,
                        sourceLabel = trackSourceLabel(row.copy.source),
                        onClick = { onPlayFrom(index) },
                        trailing = {
                            LibrarySongMenu(
                                row = row,
                                onPlayNext = { onPlayNext(index) },
                                onAddToQueue = { onAddToQueue(index) },
                            )
                        },
                    )
                }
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
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
) {
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val (playNext, addToQueue) = songActionReporter(report, onPlayNext, onAddToQueue)
        ArtistBody(state, onBack, onAlbum, onPlayFrom, playNext, addToQueue)
    }
}

@Composable
private fun ArtistBody(
    state: ArtistUiState,
    onBack: () -> Unit,
    onAlbum: (String) -> Unit,
    onPlayFrom: (Int) -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
) {
    val playLabel = stringResource(R.string.artist_play_all_cd, state.name)
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = isolate(state.name.ifBlank { stringResource(R.string.unknown_artist) }),
                    style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Content),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
        )
        when {
            state.loading -> StatusMessage(
                title = stringResource(R.string.state_loading_title),
                body = stringResource(R.string.state_loading_body),
                icon = Icons.Filled.Person,
                modifier = Modifier.fillMaxSize(),
                loading = true,
            )
            state.missing -> StatusMessage(
                title = stringResource(R.string.artist_missing),
                body = stringResource(R.string.artist_missing_hint),
                icon = Icons.Filled.Error,
                modifier = Modifier.fillMaxSize(),
            )
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                item(key = "play", contentType = "header") {
                    Button(
                        onClick = { onPlayFrom(0) },
                        enabled = state.tracks.isNotEmpty(),
                        modifier = Modifier
                            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm)
                            .heightIn(min = NavaSpacing.touch)
                            .semantics { contentDescription = playLabel },
                    ) {
                        Text(stringResource(R.string.artist_play_all))
                    }
                }
                if (state.albums.isNotEmpty()) {
                    item(key = "albums-label", contentType = "label") {
                        Text(
                            text = stringResource(R.string.section_albums),
                            modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
                            style = MaterialTheme.typography.titleMedium,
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
                                        modifier = Modifier.width(140.dp).heightIn(min = 140.dp),
                                    )
                                    Text(
                                        text = isolate(album.title),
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
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                itemsIndexed(state.tracks, key = { _, row -> row.copy.id.value }, contentType = { _, _ -> "song" }) { index, row ->
                    TrackRow(
                        title = row.copy.title.ifBlank { stringResource(R.string.unknown_title) },
                        artist = row.copy.artists.joinToString().ifBlank { stringResource(R.string.unknown_artist) },
                        durationMs = row.copy.durationMs,
                        albumId = row.mediaStoreAlbumId,
                        sourceLabel = trackSourceLabel(row.copy.source),
                        onClick = { onPlayFrom(index) },
                        trailing = {
                            LibrarySongMenu(
                                row = row,
                                onPlayNext = { onPlayNext(index) },
                                onAddToQueue = { onAddToQueue(index) },
                            )
                        },
                    )
                }
            }
        }
    }
}
