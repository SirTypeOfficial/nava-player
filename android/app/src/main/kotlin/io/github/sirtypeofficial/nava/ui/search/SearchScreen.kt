// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.LocalNavaSpacing
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.ui.components.SkeletonLines
import io.github.sirtypeofficial.nava.ui.components.TrackMenuButton
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.components.navaItemPlacement
import io.github.sirtypeofficial.nava.ui.components.songActionReporter
import io.github.sirtypeofficial.nava.ui.components.toSongSwipe
import io.github.sirtypeofficial.nava.ui.components.trackSourceLabel
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.library.creditLabel
import io.github.sirtypeofficial.nava.ui.playlist.rememberLibraryTrackOpen
import io.github.sirtypeofficial.nava.ui.shell.ApplyShellScroll
import io.github.sirtypeofficial.nava.ui.shell.LocalSearchFocusRequest
import kotlinx.coroutines.Dispatchers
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
            computeContext = Dispatchers.Default,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val songs = viewModel.songs.collectAsLazyPagingItems()
    SearchScreen(
        state = state,
        songs = songs,
        onQuery = viewModel::onQueryChange,
        onSubmit = viewModel::submitQuery,
        onClear = viewModel::clear,
        onPlay = viewModel::playAt,
        onPlayNext = viewModel::playNextAt,
        onAddToQueue = viewModel::addToQueueAt,
        onRemoveRecent = viewModel::removeRecent,
        onClearRecent = viewModel::clearRecent,
        onAlbum = onAlbum,
        onArtist = onArtist,
    )
}

@Composable
fun SearchScreen(
    state: SearchUiState,
    songs: LazyPagingItems<LibraryRow>,
    onQuery: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onPlay: (Int) -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
) {
    val spacing = LocalNavaSpacing.current
    val shapes = LocalNavaShapes.current
    val focusRequest = LocalSearchFocusRequest.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    var fieldFocused by remember { mutableStateOf(false) }
    LaunchedEffect(focusRequest) {
        withFrameNanos { }
        focusRequester.requestFocus()
        keyboard?.show()
    }
    BackHandler(enabled = searchBackConsumes(imeBottom, fieldFocused)) {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
    }
    val scheme = MaterialTheme.colorScheme
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val (playNext, addToQueue) = songActionReporter(report, onPlayNext, onAddToQueue)
        val count = state.songCount + state.albums.size + state.artists.size
        val announcement = stringResource(R.string.search_results_count, count)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            TextField(
                value = state.query,
                onValueChange = onQuery,
                modifier = Modifier
                    .focusRequester(focusRequester)
                    .onFocusChanged { fieldFocused = it.isFocused }
                    .fillMaxWidth()
                    .heightIn(min = spacing.touch)
                    .padding(horizontal = spacing.lg, vertical = spacing.sm)
                    .semantics { testTag = "search-field" },
                singleLine = true,
                shape = RoundedCornerShape(shapes.pill),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                placeholder = { Text(stringResource(R.string.search_hint)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = scheme.surfaceContainerHigh,
                    unfocusedContainerColor = scheme.surfaceContainerHigh,
                    disabledContainerColor = scheme.surfaceContainerHigh,
                    focusedIndicatorColor = scheme.surfaceContainerHigh,
                    unfocusedIndicatorColor = scheme.surfaceContainerHigh,
                    disabledIndicatorColor = scheme.surfaceContainerHigh,
                    cursorColor = scheme.primary,
                ),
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
            if (state.query.isNotBlank() && state.hasResult) {
                Text(
                    text = announcement,
                    modifier = Modifier
                        .padding(horizontal = spacing.lg)
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = announcement
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            when {
                state.query.isBlank() -> SearchSuggestions(
                    recent = state.recent,
                    onOpenRecent = { query ->
                        onQuery(query)
                        onSubmit()
                    },
                    onRemoveRecent = onRemoveRecent,
                    onClearRecent = onClearRecent,
                )
                state.loading &&
                    songs.itemCount == 0 &&
                    state.albums.isEmpty() &&
                    state.artists.isEmpty() -> SkeletonLines(modifier = Modifier.fillMaxSize())
                state.hasResult && !state.loading && count == 0 && songs.loadState.refresh !is LoadState.Loading -> Text(
                    text = stringResource(R.string.empty_search_title),
                    modifier = Modifier.padding(spacing.lg),
                    style = MaterialTheme.typography.bodyLarge,
                )
                else -> SearchResults(
                    state = state,
                    songs = songs,
                    onPlay = onPlay,
                    playNext = playNext,
                    addToQueue = addToQueue,
                    onAlbum = onAlbum,
                    onArtist = onArtist,
                )
            }
        }
    }
}

internal fun searchBackConsumes(imeBottomPx: Int, fieldFocused: Boolean): Boolean =
    imeBottomPx > 0 || fieldFocused

@Composable
private fun SearchSuggestions(
    recent: List<String>,
    onOpenRecent: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
) {
    if (recent.isEmpty()) return
    val spacing = LocalNavaSpacing.current
    val listState = rememberLazyListState()
    ApplyShellScroll(listState)
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        item(key = "recent-label", contentType = "label") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = spacing.lg, end = spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.search_recent),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                TextButton(
                    onClick = onClearRecent,
                    modifier = Modifier
                        .heightIn(min = spacing.touch)
                        .semantics { testTag = "search-recent-clear" },
                ) {
                    Text(stringResource(R.string.search_clear_recent))
                }
            }
        }
        itemsIndexed(recent, key = { _, query -> "recent-$query" }, contentType = { _, _ -> "recent" }) { index, query ->
            val shown = isolate(query)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = spacing.touch),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = spacing.touch)
                        .clickable(role = Role.Button, onClick = { onOpenRecent(query) })
                        .padding(horizontal = spacing.lg, vertical = spacing.sm)
                        .semantics { testTag = "search-recent-$index" },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = shown,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { onRemoveRecent(query) },
                    modifier = Modifier.semantics { testTag = "search-recent-remove-$index" },
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.search_remove_recent, shown),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResults(
    state: SearchUiState,
    songs: LazyPagingItems<LibraryRow>,
    onPlay: (Int) -> Unit,
    playNext: (Int) -> Unit,
    addToQueue: (Int) -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
) {
    val spacing = LocalNavaSpacing.current
    val listState = rememberLazyListState()
    ApplyShellScroll(listState)
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        if (state.songCount > 0 || songs.itemCount > 0) {
            item(key = "songs-label", contentType = "label") { SectionLabel(R.string.library_tab_songs) }
            items(
                count = songs.itemCount,
                key = { index -> songs.peek(index)?.copy?.id?.value?.let { "s-$it" } ?: "s-$index" },
                contentType = { _ -> "song" },
            ) { index ->
                val row = songs[index] ?: return@items
                val openSong = rememberLibraryTrackOpen(
                    row = row,
                    onPlayNext = { playNext(index) },
                    onAddToQueue = { addToQueue(index) },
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
                    onClick = { onPlay(index) },
                    onLongClick = openSong,
                    trailing = { TrackMenuButton(openSong) },
                    swipe = row.toSongSwipe(),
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
                    modifier = navaItemPlacement(),
                    title = creditLabel(
                        album.title,
                        stringResource(R.string.credits_unknown),
                        stringResource(R.string.unknown_album),
                    ),
                    artist = creditLabel(
                        album.artistName,
                        stringResource(R.string.credits_unknown),
                        stringResource(R.string.unknown_artist),
                    ),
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
                    modifier = navaItemPlacement(),
                    title = creditLabel(
                        artist.name,
                        stringResource(R.string.credits_unknown),
                        stringResource(R.string.unknown_artist),
                    ),
                    artist = "",
                    durationMs = null,
                    onClick = { onArtist(artist.id.value) },
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(label: Int) {
    val spacing = LocalNavaSpacing.current
    Text(
        text = stringResource(label),
        modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.sm),
        style = MaterialTheme.typography.titleMedium,
    )
}
