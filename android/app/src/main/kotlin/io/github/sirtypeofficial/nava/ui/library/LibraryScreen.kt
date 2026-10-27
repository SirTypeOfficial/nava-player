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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sort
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
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.settings.SongSortField
import io.github.sirtypeofficial.nava.model.Album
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
import io.github.sirtypeofficial.nava.ui.playlist.LibrarySongMenu
import io.github.sirtypeofficial.nava.ui.playlist.PlaylistsPane
import io.github.sirtypeofficial.nava.ui.playlist.SmartList
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.components.songActionReporter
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
        onTab = viewModel::selectTab,
        onPlay = viewModel::playAt,
        onPlayNext = viewModel::playNextAt,
        onAddToQueue = viewModel::addToQueueAt,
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
    onTab: (LibraryTab) -> Unit,
    onPlay: (Int) -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
    onSort: (SongSort) -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    playlistContent: @Composable (report: (String) -> Unit) -> Unit,
    onGrant: () -> Unit,
    onRetry: () -> Unit,
) {
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val (playNext, addToQueue) = songActionReporter(report, onPlayNext, onAddToQueue)
        LibraryColumn(state, onTab, onPlay, playNext, addToQueue, onSort, onAlbum, onArtist, onGrant, onRetry, report, playlistContent)
    }
}

@Composable
private fun LibraryColumn(
    state: LibraryUiState,
    onTab: (LibraryTab) -> Unit,
    onPlay: (Int) -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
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
            val tabEmpty = when (state.tab) {
                LibraryTab.Songs -> state.songs.isEmpty()
                LibraryTab.Albums -> state.albums.isEmpty()
                LibraryTab.Artists -> state.artists.isEmpty()
                LibraryTab.Playlists -> false
            }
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
                state.scanFailed && !state.scanning && tabEmpty -> StatusMessage(
                    title = stringResource(R.string.state_library_error_title),
                    body = stringResource(R.string.state_library_error_body),
                    icon = Icons.Filled.Error,
                    modifier = Modifier.fillMaxSize(),
                    action = stringResource(R.string.action_retry),
                    onAction = onRetry,
                )
                state.loading && !state.scanning -> StatusMessage(
                    title = stringResource(R.string.state_loading_title),
                    body = stringResource(R.string.state_loading_body),
                    icon = Icons.Filled.MusicNote,
                    modifier = Modifier.fillMaxSize(),
                    loading = true,
                )
                state.tab == LibraryTab.Songs && state.songs.isEmpty() && !state.scanning -> StatusMessage(
                    title = stringResource(R.string.empty_library_title),
                    body = stringResource(R.string.empty_library_body),
                    icon = Icons.Filled.MusicNote,
                    modifier = Modifier.fillMaxSize(),
                )
                state.tab == LibraryTab.Albums && state.albums.isEmpty() && !state.scanning -> StatusMessage(
                    title = stringResource(R.string.empty_albums_title),
                    body = stringResource(R.string.empty_albums_body),
                    icon = Icons.Filled.Album,
                    modifier = Modifier.fillMaxSize(),
                    action = stringResource(R.string.action_show_songs),
                    onAction = { onTab(LibraryTab.Songs) },
                )
                state.tab == LibraryTab.Artists && state.artists.isEmpty() && !state.scanning -> StatusMessage(
                    title = stringResource(R.string.empty_artists_title),
                    body = stringResource(R.string.empty_artists_body),
                    icon = Icons.Filled.Person,
                    modifier = Modifier.fillMaxSize(),
                    action = stringResource(R.string.action_show_songs),
                    onAction = { onTab(LibraryTab.Songs) },
                )
                state.tab == LibraryTab.Songs -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(state.songs, key = { _, row -> row.copy.id.value }, contentType = { _, _ -> "song" }) { index, row ->
                        TrackRow(
                            title = row.copy.title.ifBlank { stringResource(R.string.unknown_title) },
                            artist = row.copy.artists.joinToString().ifBlank { stringResource(R.string.unknown_artist) },
                            durationMs = row.copy.durationMs,
                            albumId = row.mediaStoreAlbumId,
                            onClick = { onPlay(index) },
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
                state.tab == LibraryTab.Albums -> AlbumGrid(state.albums, onAlbum)
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.artists, key = { it.id.value }, contentType = { "artist" }) { artist ->
                        TrackRow(
                            title = artist.name,
                            artist = pluralStringResource(R.plurals.song_count, artist.trackCount, artist.trackCount),
                            durationMs = null,
                            onClick = { onArtist(artist.id.value) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumGrid(albums: List<Album>, onAlbum: (String) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 3 else 2
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(NavaSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NavaSpacing.lg),
        ) {
            items(albums, key = { it.id.value }, contentType = { "album" }) { album ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAlbum(album.id.value) },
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
        }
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
