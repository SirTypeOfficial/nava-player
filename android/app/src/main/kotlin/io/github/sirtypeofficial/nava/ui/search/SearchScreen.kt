// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.ui.components.SkeletonLines
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.trackSourceLabel
import io.github.sirtypeofficial.nava.ui.playlist.LibrarySongMenu
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.components.songActionReporter
import org.koin.core.context.GlobalContext

@Composable
fun SearchRoute(
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
) {
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel {
        SearchViewModel(
            repository = koin.get(),
            player = koin.get(),
            settings = koin.get(),
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val songs = viewModel.songs.collectAsLazyPagingItems()
    SearchScreen(
        state = state,
        songs = songs,
        onQuery = viewModel::onQueryChange,
        onClear = viewModel::clear,
        onPlay = viewModel::playAt,
        onPlayNext = viewModel::playNextAt,
        onAddToQueue = viewModel::addToQueueAt,
        onAlbum = onAlbum,
        onArtist = onArtist,
    )
}

@Composable
fun SearchScreen(
    state: SearchUiState,
    songs: LazyPagingItems<LibraryRow>,
    onQuery: (String) -> Unit,
    onClear: () -> Unit,
    onPlay: (Int) -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
) {
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val (playNext, addToQueue) = songActionReporter(report, onPlayNext, onAddToQueue)
        val count = state.songCount + state.albums.size + state.artists.size
        val announcement = stringResource(R.string.search_results_count, count)
        Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = {
            Text(stringResource(R.string.nav_search), style = MaterialTheme.typography.titleLarge)
        })
        OutlinedTextField(
            value = state.query,
            onValueChange = onQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
            placeholder = { Text(stringResource(R.string.search_hint)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.search_clear))
                    }
                }
            },
        )
        if (state.loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        if (state.hasResult) {
            Text(
                text = announcement,
                modifier = Modifier
                    .padding(horizontal = NavaSpacing.lg)
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = announcement
                    },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        when {
            state.query.isNotBlank() &&
                state.loading &&
                songs.itemCount == 0 &&
                state.albums.isEmpty() &&
                state.artists.isEmpty() -> SkeletonLines(modifier = Modifier.fillMaxSize())
            state.query.isBlank() -> Text(
                text = stringResource(R.string.search_idle),
                modifier = Modifier.padding(NavaSpacing.lg),
                style = MaterialTheme.typography.bodyLarge,
            )
            state.hasResult && !state.loading && count == 0 && songs.loadState.refresh !is LoadState.Loading -> Text(
                text = stringResource(R.string.empty_search_title),
                modifier = Modifier.padding(NavaSpacing.lg),
                style = MaterialTheme.typography.bodyLarge,
            )
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (state.songCount > 0 || songs.itemCount > 0) {
                    item(key = "songs-label", contentType = "label") { SectionLabel(R.string.library_tab_songs) }
                    items(
                        count = songs.itemCount,
                        key = { index -> songs.peek(index)?.copy?.id?.value?.let { "s-$it" } ?: "s-$index" },
                        contentType = { _ -> "song" },
                    ) { index ->
                        val row = songs[index] ?: return@items
                        TrackRow(
                            title = row.copy.title.ifBlank { stringResource(R.string.unknown_title) },
                            artist = row.copy.artists.joinToString().ifBlank { stringResource(R.string.unknown_artist) },
                            durationMs = row.copy.durationMs,
                            albumId = row.mediaStoreAlbumId,
                            sourceLabel = trackSourceLabel(row.copy.source),
                            onClick = { onPlay(index) },
                            trailing = {
                                LibrarySongMenu(
                                    row = row,
                                    onPlayNext = { playNext(index) },
                                    onAddToQueue = { addToQueue(index) },
                                )
                            },
                        )
                    }
                    if (songs.loadState.append is LoadState.Loading) {
                        item(key = "songs-append", contentType = "append") {
                            SkeletonLines(rows = 2, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                if (state.albums.isNotEmpty()) {
                    item(key = "albums-label", contentType = "label") { SectionLabel(R.string.library_tab_albums) }
                    itemsIndexed(state.albums, key = { _, album -> "al-${album.id.value}" }, contentType = { _, _ -> "album" }) { _, album ->
                        TrackRow(
                            title = album.title.ifBlank { stringResource(R.string.unknown_title) },
                            artist = album.artistName.orEmpty().ifBlank { stringResource(R.string.unknown_artist) },
                            durationMs = null,
                            albumId = album.mediaStoreAlbumId,
                            onClick = { onAlbum(album.id.value) },
                        )
                    }
                }
                if (state.artists.isNotEmpty()) {
                    item(key = "artists-label", contentType = "label") { SectionLabel(R.string.library_tab_artists) }
                    itemsIndexed(state.artists, key = { _, artist -> "ar-${artist.id.value}" }, contentType = { _, _ -> "artist" }) { _, artist ->
                        TrackRow(
                            title = artist.name,
                            artist = "",
                            durationMs = null,
                            onClick = { onArtist(artist.id.value) },
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun SectionLabel(label: Int) {
    Text(
        text = stringResource(label),
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        style = MaterialTheme.typography.titleMedium,
    )
}
