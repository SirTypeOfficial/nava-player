// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.library

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.settings.SongSortField
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.model.NoopCrashReporter
import io.github.sirtypeofficial.nava.ui.access.AndroidDevicePermissions
import io.github.sirtypeofficial.nava.ui.access.MusicSourceScanner
import io.github.sirtypeofficial.nava.ui.access.audioPermission
import io.github.sirtypeofficial.nava.ui.access.findActivity
import io.github.sirtypeofficial.nava.ui.access.playbackPermissions
import io.github.sirtypeofficial.nava.ui.components.AlbumArt
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.trackSourceLabel
import io.github.sirtypeofficial.nava.ui.playlist.LibrarySongMenu
import io.github.sirtypeofficial.nava.ui.playlist.PlaylistsPane
import io.github.sirtypeofficial.nava.ui.playlist.SmartList
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.format.isolate
import org.koin.core.context.GlobalContext

@Composable
fun LibraryRoute(
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    onPlaylist: (String) -> Unit,
    onSmartPlaylist: (SmartList) -> Unit,
) {
    val context = LocalContext.current
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel {
        LibraryViewModel(
            repository = koin.get(),
            player = koin.get(),
            permissions = AndroidDevicePermissions(context.applicationContext),
            scanner = MusicSourceScanner(koin.get()),
            settings = koin.get(),
            crashReporter = koin.getOrNull<CrashReporter>() ?: NoopCrashReporter,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val songs = viewModel.songs.collectAsLazyPagingItems()
    val albums = viewModel.albums.collectAsLazyPagingItems()
    val artists = viewModel.artists.collectAsLazyPagingItems()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onPermissionResult(AndroidDevicePermissions(context.applicationContext).audioGranted())
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var asked by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        asked = true
        viewModel.onPermissionResult(result[audioPermission()] == true)
    }
    LibraryScreen(
        state = state,
        songs = songs,
        albums = albums,
        artists = artists,
        onTab = viewModel::selectTab,
        onPlay = viewModel::play,
        onPlayNext = viewModel::playNext,
        onAddToQueue = viewModel::addToQueue,
        onPlayAll = viewModel::playAll,
        onSort = viewModel::setSongSort,
        onAlbum = onAlbum,
        onArtist = onArtist,
        playlistContent = { report ->
            PlaylistsPane(
                onOpenUser = onPlaylist,
                onOpenSmart = onSmartPlaylist,
                report = report,
            )
        },
        onRetry = viewModel::retryScan,
        onGrant = {
            val activity = context.findActivity()
            val permission = audioPermission()
            val blocked = asked && activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
            if (blocked) {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    ),
                )
            } else {
                launcher.launch(playbackPermissions())
            }
        },
    )
}

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    songs: LazyPagingItems<LibraryRow>,
    albums: LazyPagingItems<Album>,
    artists: LazyPagingItems<Artist>,
    onTab: (LibraryTab) -> Unit,
    onPlay: (String) -> Unit,
    onPlayNext: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onSort: (SongSort) -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    playlistContent: @Composable (report: (String) -> Unit) -> Unit,
    onGrant: () -> Unit,
    onRetry: () -> Unit,
) {
    val playNextMessage = stringResource(R.string.snackbar_play_next)
    val queuedMessage = stringResource(R.string.snackbar_added_to_queue)
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        LibraryColumn(
            state = state,
            songs = songs,
            albums = albums,
            artists = artists,
            onTab = onTab,
            onPlay = onPlay,
            onPlayNext = { id ->
                onPlayNext(id)
                report(playNextMessage)
            },
            onAddToQueue = { id ->
                onAddToQueue(id)
                report(queuedMessage)
            },
            onPlayAll = onPlayAll,
            onSort = onSort,
            onAlbum = onAlbum,
            onArtist = onArtist,
            onGrant = onGrant,
            onRetry = onRetry,
            report = report,
            playlistContent = playlistContent,
        )
    }
}

@Composable
private fun LibraryColumn(
    state: LibraryUiState,
    songs: LazyPagingItems<LibraryRow>,
    albums: LazyPagingItems<Album>,
    artists: LazyPagingItems<Artist>,
    onTab: (LibraryTab) -> Unit,
    onPlay: (String) -> Unit,
    onPlayNext: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onSort: (SongSort) -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    onGrant: () -> Unit,
    onRetry: () -> Unit,
    report: (String) -> Unit,
    playlistContent: @Composable (report: (String) -> Unit) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.app_name)) },
            actions = {
                if (state.tab == LibraryTab.Songs && state.access == AccessState.Ready) {
                    SongSortMenu(state.songSort, onSort)
                }
            },
        )
        ScrollableTabRow(selectedTabIndex = state.tab.ordinal, edgePadding = NavaSpacing.lg) {
            LibraryTab.entries.forEach { tab ->
                Tab(
                    selected = state.tab == tab,
                    onClick = { onTab(tab) },
                    text = { Text(stringResource(tab.label())) },
                )
            }
        }
        if (state.scanning) {
            if (state.scanTotal > 0) {
                val fraction = state.scanDone.toFloat() / state.scanTotal.toFloat()
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Text(
                text = stringResource(R.string.library_scanning, state.scanDone, state.scanTotal),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            val page = when (state.tab) {
                LibraryTab.Songs -> songs
                LibraryTab.Albums -> albums
                LibraryTab.Artists -> artists
                LibraryTab.Playlists -> null
            }
            val idleEmpty = page != null && page.itemCount == 0 && page.loadState.refresh is LoadState.NotLoading
            val waiting = page != null && page.itemCount == 0 &&
                (state.loading || page.loadState.refresh is LoadState.Loading)
            when {
                state.tab == LibraryTab.Playlists -> playlistContent(report)
                state.access == AccessState.NeedsPermission -> StatusMessage(
                    title = stringResource(R.string.empty_permission_title),
                    body = stringResource(R.string.empty_permission_body),
                    icon = Icons.Filled.MusicOff,
                    modifier = Modifier.fillMaxSize(),
                    action = stringResource(R.string.permission_allow),
                    onAction = onGrant,
                )
                state.scanFailed && !state.scanning && idleEmpty -> StatusMessage(
                    title = stringResource(R.string.state_library_error_title),
                    body = stringResource(R.string.state_library_error_body),
                    icon = Icons.Filled.Error,
                    modifier = Modifier.fillMaxSize(),
                    action = stringResource(R.string.action_retry),
                    onAction = onRetry,
                )
                page != null && page.itemCount == 0 && page.loadState.refresh is LoadState.Error -> StatusMessage(
                    title = stringResource(R.string.state_page_error_title),
                    body = stringResource(R.string.state_page_error_body),
                    icon = Icons.Filled.Error,
                    modifier = Modifier.fillMaxSize(),
                    action = stringResource(R.string.action_retry),
                    onAction = page::retry,
                )
                waiting && !state.scanning -> StatusMessage(
                    title = stringResource(R.string.state_loading_title),
                    body = stringResource(R.string.state_loading_body),
                    icon = Icons.Filled.MusicNote,
                    modifier = Modifier.fillMaxSize(),
                    loading = true,
                )
                state.tab == LibraryTab.Songs && idleEmpty && !state.scanning -> StatusMessage(
                    title = stringResource(R.string.empty_library_title),
                    body = stringResource(R.string.empty_library_body),
                    icon = Icons.Filled.MusicNote,
                    modifier = Modifier.fillMaxSize(),
                )
                state.tab == LibraryTab.Albums && idleEmpty && !state.scanning -> StatusMessage(
                    title = stringResource(R.string.empty_albums_title),
                    body = stringResource(R.string.empty_albums_body),
                    icon = Icons.Filled.Album,
                    modifier = Modifier.fillMaxSize(),
                    action = stringResource(R.string.action_show_songs),
                    onAction = { onTab(LibraryTab.Songs) },
                )
                state.tab == LibraryTab.Artists && idleEmpty && !state.scanning -> StatusMessage(
                    title = stringResource(R.string.empty_artists_title),
                    body = stringResource(R.string.empty_artists_body),
                    icon = Icons.Filled.Person,
                    modifier = Modifier.fillMaxSize(),
                    action = stringResource(R.string.action_show_songs),
                    onAction = { onTab(LibraryTab.Songs) },
                )
                state.tab == LibraryTab.Songs -> SongPagingList(songs, onPlay, onPlayNext, onAddToQueue, onPlayAll)
                state.tab == LibraryTab.Albums -> AlbumGrid(albums, onAlbum)
                else -> ArtistPagingList(artists, onArtist)
            }
        }
    }
}

@Composable
private fun SongPagingList(
    songs: LazyPagingItems<LibraryRow>,
    onPlay: (String) -> Unit,
    onPlayNext: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onPlayAll: (Boolean) -> Unit,
) {
    val unknownTitle = stringResource(R.string.unknown_title)
    val unknownArtist = stringResource(R.string.unknown_artist)
    Column(modifier = Modifier.fillMaxSize()) {
        if (songs.itemCount > 0) {
            SongPlayActions(onPlayAll)
        }
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(
                count = songs.itemCount,
                key = { index -> songs.peek(index)?.copy?.id?.value ?: "song-$index" },
                contentType = { _ -> "song" },
            ) { index ->
                val row = songs[index] ?: return@items
                TrackRow(
                    title = row.copy.title.ifBlank { unknownTitle },
                    artist = row.copy.artists.joinToString().ifBlank { unknownArtist },
                    durationMs = row.copy.durationMs,
                    albumId = row.mediaStoreAlbumId,
                    sourceLabel = trackSourceLabel(row.copy.source),
                    onClick = { onPlay(row.copy.id.value) },
                    trailing = {
                        LibrarySongMenu(
                            row = row,
                            onPlayNext = { onPlayNext(row.copy.id.value) },
                            onAddToQueue = { onAddToQueue(row.copy.id.value) },
                        )
                    },
                )
            }
            item(key = "songs-append", contentType = "append") {
                PagingAppend(songs.loadState.append, songs::retry, Icons.Filled.MusicNote)
            }
        }
    }
}

@Composable
private fun SongPlayActions(onPlayAll: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
    ) {
        Button(
            onClick = { onPlayAll(false) },
            modifier = Modifier.weight(1f).heightIn(min = NavaSpacing.touch),
        ) { Text(stringResource(R.string.action_play_all), maxLines = 1) }
        Button(
            onClick = { onPlayAll(true) },
            modifier = Modifier.weight(1f).heightIn(min = NavaSpacing.touch),
        ) { Text(stringResource(R.string.action_shuffle), maxLines = 1) }
    }
}

@Composable
private fun ArtistPagingList(artists: LazyPagingItems<Artist>, onArtist: (String) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(
            count = artists.itemCount,
            key = { index -> artists.peek(index)?.id?.value ?: "artist-$index" },
            contentType = { _ -> "artist" },
        ) { index ->
            val artist = artists[index] ?: return@items
            TrackRow(
                title = artist.name,
                artist = pluralStringResource(R.plurals.song_count, artist.trackCount, artist.trackCount),
                durationMs = null,
                onClick = { onArtist(artist.id.value) },
            )
        }
        item(key = "artists-append", contentType = "append") {
            PagingAppend(artists.loadState.append, artists::retry, Icons.Filled.Person)
        }
    }
}

@Composable
private fun AlbumGrid(albums: LazyPagingItems<Album>, onAlbum: (String) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 3 else 2
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(NavaSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NavaSpacing.lg),
        ) {
            items(
                count = albums.itemCount,
                key = { index -> albums.peek(index)?.id?.value ?: "album-$index" },
                contentType = { _ -> "album" },
            ) { index ->
                val album = albums[index] ?: return@items
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onAlbum(album.id.value) },
                    verticalArrangement = Arrangement.spacedBy(NavaSpacing.xs),
                ) {
                    AlbumArt(
                        albumId = album.mediaStoreAlbumId,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    )
                    Text(
                        text = isolate(album.title),
                        style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = isolate(album.artistName.orEmpty()),
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            item(key = "albums-append", contentType = "append", span = { GridItemSpan(maxLineSpan) }) {
                PagingAppend(albums.loadState.append, albums::retry, Icons.Filled.Album)
            }
        }
    }
}

@Composable
private fun PagingAppend(append: LoadState, onRetry: () -> Unit, icon: ImageVector) {
    when (append) {
        is LoadState.Loading -> StatusMessage(
            title = stringResource(R.string.state_loading_title),
            body = stringResource(R.string.state_loading_body),
            icon = icon,
            modifier = Modifier.fillMaxWidth(),
            loading = true,
        )
        is LoadState.Error -> StatusMessage(
            title = stringResource(R.string.state_page_error_title),
            body = stringResource(R.string.state_page_error_body),
            icon = Icons.Filled.Error,
            modifier = Modifier.fillMaxWidth(),
            action = stringResource(R.string.action_retry),
            onAction = onRetry,
        )
        is LoadState.NotLoading -> Unit
    }
}

@Composable
private fun SongSortMenu(sort: SongSort, onSort: (SongSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.Sort, contentDescription = stringResource(R.string.action_sort))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SongSortField.entries.forEach { field ->
                val selected = sort.field == field
                DropdownMenuItem(
                    text = { Text(stringResource(field.label())) },
                    onClick = {
                        val next = if (selected) {
                            sort.copy(descending = !sort.descending)
                        } else {
                            sort.copy(field = field, descending = false)
                        }
                        onSort(next)
                        open = false
                    },
                    trailingIcon = if (selected) {
                        {
                            val icon = if (sort.descending) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward
                            val description = stringResource(
                                if (sort.descending) R.string.sort_descending else R.string.sort_ascending,
                            )
                            Icon(icon, contentDescription = description)
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

private fun SongSortField.label(): Int = when (this) {
    SongSortField.Title -> R.string.sort_title
    SongSortField.Artist -> R.string.sort_artist
    SongSortField.Album -> R.string.sort_album
    SongSortField.DateAdded -> R.string.sort_date_added
    SongSortField.Duration -> R.string.sort_duration
    SongSortField.FileName -> R.string.sort_file_name
}

private fun LibraryTab.label(): Int = when (this) {
    LibraryTab.Songs -> R.string.library_tab_songs
    LibraryTab.Albums -> R.string.library_tab_albums
    LibraryTab.Artists -> R.string.library_tab_artists
    LibraryTab.Playlists -> R.string.library_tab_playlists
}
