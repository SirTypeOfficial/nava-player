// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaRadius
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.designsystem.ThemeAccentSwatches
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.ui.components.SkeletonLines
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.navaItemPlacement
import io.github.sirtypeofficial.nava.ui.components.toSongSwipe
import io.github.sirtypeofficial.nava.ui.library.creditLabel
import io.github.sirtypeofficial.nava.ui.components.trackSourceLabel
import io.github.sirtypeofficial.nava.ui.components.TrackMenuButton
import io.github.sirtypeofficial.nava.ui.playlist.rememberLibraryTrackOpen
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.components.songActionReporter
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.shell.ApplyShellScroll
import io.github.sirtypeofficial.nava.ui.shell.LocalSearchFocusRequest
import kotlinx.coroutines.Dispatchers
import org.koin.core.context.GlobalContext

@Composable
fun SearchRoute(
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    onOpenArtists: () -> Unit,
    onOpenAlbums: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenTelegram: () -> Unit,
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
        onOpenArtists = onOpenArtists,
        onOpenAlbums = onOpenAlbums,
        onOpenPlaylists = onOpenPlaylists,
        onOpenFolders = onOpenFolders,
        onOpenTelegram = onOpenTelegram,
        onPlayPick = viewModel::playPick,
        onRemovePick = viewModel::removePick,
        onClearPicks = viewModel::clearPicks,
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
    onOpenArtists: () -> Unit,
    onOpenAlbums: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenTelegram: () -> Unit,
    onPlayPick: (Int) -> Unit = {},
    onRemovePick: (String) -> Unit = {},
    onClearPicks: () -> Unit = {},
) {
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
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val (playNext, addToQueue) = songActionReporter(report, onPlayNext, onAddToQueue)
        val count = state.songCount + state.albums.size + state.artists.size
        val announcement = stringResource(R.string.search_results_count, count)
        Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = {
            Text(stringResource(R.string.nav_search), style = MaterialTheme.typography.titleLarge)
        })
        TextField(
            value = state.query,
            onValueChange = onQuery,
            modifier = Modifier
                .focusRequester(focusRequester)
                .onFocusChanged { fieldFocused = it.isFocused }
                .fillMaxWidth()
                .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm)
                .semantics { testTag = "search-field" },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
            placeholder = { Text(stringResource(R.string.search_hint)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary,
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
            state.query.isBlank() -> SearchIdle(
                recent = state.recent,
                picks = state.picks,
                onOpenRecent = onQuery,
                onRemoveRecent = onRemoveRecent,
                onClearRecent = onClearRecent,
                onPlayPick = onPlayPick,
                onRemovePick = onRemovePick,
                onClearPicks = onClearPicks,
                onOpenArtists = onOpenArtists,
                onOpenAlbums = onOpenAlbums,
                onOpenPlaylists = onOpenPlaylists,
                onOpenFolders = onOpenFolders,
                onOpenTelegram = onOpenTelegram,
            )
            state.hasResult && !state.loading && count == 0 && songs.loadState.refresh !is LoadState.Loading -> Text(
                text = stringResource(R.string.empty_search_title),
                modifier = Modifier.padding(NavaSpacing.lg),
                style = MaterialTheme.typography.bodyLarge,
            )
            else -> {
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
                            onClick = {
                                onSubmit()
                                onPlay(index)
                            },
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
                            onClick = {
                                onSubmit()
                                onAlbum(album.id.value)
                            },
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
                            onClick = {
                                onSubmit()
                                onArtist(artist.id.value)
                            },
                        )
                    }
                }
            }
            }
        }
        }
    }
}

internal fun searchBackConsumes(imeBottomPx: Int, fieldFocused: Boolean): Boolean =
    imeBottomPx > 0 || fieldFocused

@Composable
private fun SectionLabel(label: Int) {
    Text(
        text = stringResource(label),
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun SearchIdle(
    recent: List<String>,
    picks: List<PickedSong>,
    onOpenRecent: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onPlayPick: (Int) -> Unit,
    onRemovePick: (String) -> Unit,
    onClearPicks: () -> Unit,
    onOpenArtists: () -> Unit,
    onOpenAlbums: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenTelegram: () -> Unit,
) {
    val tiles = searchBrowseTiles(hasGenres = false)
    val rows = tiles.chunked(2)
    val listState = rememberLazyListState()
    ApplyShellScroll(listState)
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        // 0.8.3: typed-query history replaced by picked songs (owner request); kept for reference.
        // if (recent.isNotEmpty()) {
        //     item(key = "recent-label", contentType = "label") {
        //         Row(
        //             modifier = Modifier
        //                 .fillMaxWidth()
        //                 .padding(start = NavaSpacing.lg, end = NavaSpacing.sm),
        //             verticalAlignment = Alignment.CenterVertically,
        //         ) {
        //             Text(
        //                 text = stringResource(R.string.search_recent),
        //                 modifier = Modifier.weight(1f),
        //                 style = MaterialTheme.typography.titleLarge,
        //                 fontWeight = FontWeight.Bold,
        //             )
        //             TextButton(onClick = onClearRecent) {
        //                 Text(stringResource(R.string.search_clear_recent))
        //             }
        //         }
        //     }
        //     items(recent, key = { "recent-$it" }, contentType = { "recent" }) { query ->
        //         Row(
        //             modifier = Modifier
        //                 .fillMaxWidth()
        //                 .heightIn(min = NavaSpacing.touch),
        //             verticalAlignment = Alignment.CenterVertically,
        //         ) {
        //             Row(
        //                 modifier = Modifier
        //                     .weight(1f)
        //                     .clickable(role = Role.Button, onClick = { onOpenRecent(query) })
        //                     .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        //                 verticalAlignment = Alignment.CenterVertically,
        //                 horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
        //             ) {
        //                 Icon(
        //                     imageVector = Icons.Filled.History,
        //                     contentDescription = null,
        //                     tint = MaterialTheme.colorScheme.primary,
        //                 )
        //                 Text(
        //                     text = query,
        //                     style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
        //                     maxLines = 1,
        //                     overflow = TextOverflow.Ellipsis,
        //                 )
        //             }
        //             IconButton(onClick = { onRemoveRecent(query) }) {
        //                 Icon(
        //                     imageVector = Icons.Filled.Close,
        //                     contentDescription = stringResource(R.string.search_remove_recent, query),
        //                     tint = MaterialTheme.colorScheme.primary,
        //                 )
        //             }
        //         }
        //     }
        // }
        if (picks.isNotEmpty()) {
            item(key = "picks-label", contentType = "label") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = NavaSpacing.lg, end = NavaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.search_recently_picked),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(onClick = onClearPicks, modifier = Modifier.semantics { testTag = "search-picks-clear" }) {
                        Text(stringResource(R.string.search_clear_recent))
                    }
                }
            }
            itemsIndexed(picks, key = { _, p -> "pick-" + p.copyId }) { index, pick ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayPick(index) }
                        .semantics { testTag = "search-pick-$index" }
                        .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = NavaSpacing.md),
                    ) {
                        Text(
                            text = isolate(pick.title),
                            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = isolate(pick.artist),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { onRemovePick(pick.copyId) }, modifier = Modifier.semantics { testTag = "search-pick-remove-$index" }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.search_remove_recent, isolate(pick.title)),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        item(key = "browse-label", contentType = "label") {
            Text(
                text = stringResource(R.string.search_browse),
                modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        items(
            count = rows.size,
            key = { index -> rows[index].joinToString(prefix = "browse-") { it.name } },
            contentType = { "browse-row" },
        ) { index ->
            val row = rows[index]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(NavaSpacing.sm),
            ) {
                row.forEachIndexed { column, tile ->
                    BrowseTile(
                        tile = tile,
                        colorIndex = index * 2 + column,
                        modifier = Modifier.weight(1f),
                        onClick = { openBrowse(tile, onOpenArtists, onOpenAlbums, onOpenPlaylists, onOpenFolders, onOpenTelegram) },
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BrowseTile(
    tile: SearchBrowse,
    colorIndex: Int,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val argb = browseTileColor(colorIndex, ThemeAccentSwatches)
    val label = browseLabel(tile)
    Box(
        modifier = modifier
            .height(96.dp)
            .clip(RoundedCornerShape(NavaRadius.small))
            .background(Color(argb))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.BottomStart,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(NavaSpacing.md),
            color = if (labelIsBlack(argb)) Color.Black else Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun browseLabel(tile: SearchBrowse): String = when (tile) {
    SearchBrowse.Artists -> stringResource(R.string.library_tab_artists)
    SearchBrowse.Albums -> stringResource(R.string.library_tab_albums)
    SearchBrowse.Folders -> stringResource(R.string.search_browse_folders)
    SearchBrowse.Telegram -> stringResource(R.string.source_telegram)
    SearchBrowse.Genres -> stringResource(R.string.search_browse_genres)
    SearchBrowse.Playlists -> stringResource(R.string.library_tab_playlists)
}

private fun openBrowse(
    tile: SearchBrowse,
    onOpenArtists: () -> Unit,
    onOpenAlbums: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenTelegram: () -> Unit,
) {
    when (tile) {
        SearchBrowse.Artists -> onOpenArtists()
        SearchBrowse.Albums -> onOpenAlbums()
        SearchBrowse.Playlists -> onOpenPlaylists()
        SearchBrowse.Folders -> onOpenFolders()
        SearchBrowse.Telegram -> onOpenTelegram()
        SearchBrowse.Genres -> Unit
    }
}
