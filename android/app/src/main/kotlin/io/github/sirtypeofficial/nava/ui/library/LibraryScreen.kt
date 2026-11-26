// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package io.github.sirtypeofficial.nava.ui.library

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaRadius
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.settings.FolderSort
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.settings.SongSortField
import io.github.sirtypeofficial.nava.library.FavoritesRepository
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.PinnedFolderKind
import io.github.sirtypeofficial.nava.library.PinnedFolderRepository
import io.github.sirtypeofficial.nava.library.PlayStatsRepository
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.settings.FolderInclusion
import io.github.sirtypeofficial.nava.ui.settings.applyFolderInclusion
import io.github.sirtypeofficial.nava.library.PlaylistRepository
import io.github.sirtypeofficial.nava.library.folderShortcutUri
import io.github.sirtypeofficial.nava.library.manualShortcutId
import io.github.sirtypeofficial.nava.shortcuts.rememberPinShortcut
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.model.NoopCrashReporter
import io.github.sirtypeofficial.nava.startup.FirstFrameGate
import io.github.sirtypeofficial.nava.ui.access.AndroidDevicePermissions
import io.github.sirtypeofficial.nava.ui.access.AudioAccessBanner
import io.github.sirtypeofficial.nava.ui.access.MusicSourceScanner
import io.github.sirtypeofficial.nava.ui.access.audioPermission
import io.github.sirtypeofficial.nava.ui.access.findActivity
import io.github.sirtypeofficial.nava.ui.components.AlbumArt
import io.github.sirtypeofficial.nava.ui.components.GlassSortChoice
import io.github.sirtypeofficial.nava.ui.components.GlassSortMenu
import io.github.sirtypeofficial.nava.ui.components.ArtworkPlaceholder
import io.github.sirtypeofficial.nava.ui.components.SkeletonLines
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import io.github.sirtypeofficial.nava.ui.components.JumpToNowPlayingButton
import io.github.sirtypeofficial.nava.ui.components.LIST_PAGE_HEADER_ITEMS
import io.github.sirtypeofficial.nava.ui.components.ListPage
import io.github.sirtypeofficial.nava.ui.components.LocalPlayingArt
import io.github.sirtypeofficial.nava.ui.components.listContentIndex
import io.github.sirtypeofficial.nava.ui.components.pagingTitles
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.navaItemPlacement
import io.github.sirtypeofficial.nava.ui.components.rememberCopyIndex
import io.github.sirtypeofficial.nava.ui.components.toSongSwipe
import io.github.sirtypeofficial.nava.ui.components.trackSourceLabel
import io.github.sirtypeofficial.nava.ui.components.TrackMenuButton
import io.github.sirtypeofficial.nava.library.SmartPlaylists
import io.github.sirtypeofficial.nava.ui.playlist.rememberLibraryTrackOpen
import io.github.sirtypeofficial.nava.ui.playlist.PlaylistsPane
import io.github.sirtypeofficial.nava.ui.playlist.RoomSmartPlaylistSource
import io.github.sirtypeofficial.nava.ui.playlist.SmartList
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.format.isolate
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

@Composable
internal fun rememberLibraryViewModel(): LibraryViewModel {
    val context = LocalContext.current
    val owner = context.findActivity() as ComponentActivity
    val koin = remember { GlobalContext.get() }
    return viewModel(viewModelStoreOwner = owner) {
        LibraryViewModel(
            repository = koin.get(),
            player = koin.get(),
            permissions = AndroidDevicePermissions(context.applicationContext),
            scanner = MusicSourceScanner(koin.get(), awaitColdStart = koin.get<FirstFrameGate>()::awaitDrawn),
            settings = koin.get(),
            crashReporter = koin.getOrNull<CrashReporter>() ?: NoopCrashReporter,
            folderContext = koin.get<NavaDispatchers>().io,
            favoriteKeys = koin.get<FavoritesRepository>().observe(),
            playlistCounts = koin.get<PlaylistRepository>().observeAll().map { playlists -> playlists.size },
            clusterStats = koin.get<PlayStatsRepository>().observeStats(),
            smartLists = RoomSmartPlaylistSource(
                smart = koin.get<SmartPlaylists>(),
                picks = { koin.get<SettingsRepository>().searchPicks.first() },
            ),
        )
    }
}

@Composable
internal fun BindLibraryAccess(viewModel: LibraryViewModel): () -> Unit {
    val context = LocalContext.current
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
    return {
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
            launcher.launch(arrayOf(audioPermission()))
        }
    }
}

@Composable
fun LibraryListRoute(
    section: LibrarySection,
    onBack: () -> Unit,
    onOpenSongs: () -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    onPlaylist: (String) -> Unit,
    onSmartPlaylist: (SmartList) -> Unit,
    onFolder: (String) -> Unit,
    onHiddenItems: () -> Unit,
    onSettings: () -> Unit,
) {
    val viewModel = rememberLibraryViewModel()
    val onGrant = BindLibraryAccess(viewModel)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val folders = viewModel.folders.collectAsLazyPagingItems()
    val songs = viewModel.songs.collectAsLazyPagingItems()
    val albums = viewModel.albums.collectAsLazyPagingItems()
    val artists = viewModel.artists.collectAsLazyPagingItems()
    LibrarySectionScreen(
        state = state,
        songs = songs,
        albums = albums,
        artists = artists,
        onPlay = viewModel::play,
        onPlayNext = viewModel::playNext,
        onAddToQueue = viewModel::addToQueue,
        onPlayAll = viewModel::playAll,
        resolveSongIndex = viewModel::indexOfCopy,
        onSort = viewModel::setSongSort,
        onFolderSort = viewModel::setFolderSort,
        onTelegramOnly = viewModel::setTelegramOnly,
        onUnknownOnly = viewModel::setUnknownOnly,
        onHideFolder = viewModel::hideFolder,
        folders = folders,
        onFolder = onFolder,
        onHiddenItems = onHiddenItems,
        onSettings = onSettings,
        onAlbum = onAlbum,
        onArtist = onArtist,
        playlistContent = { report, notice, actions ->
            PlaylistsPane(
                onOpenUser = onPlaylist,
                onOpenSmart = onSmartPlaylist,
                report = report,
                onBack = onBack,
                notice = notice,
                actions = actions,
            )
        },
        onRetry = viewModel::retryScan,
        onRescan = viewModel::rescan,
        onCancelScan = viewModel::cancelScan,
        foundSongs = viewModel.foundSongs,
        onGrant = onGrant,
        section = section,
        onBack = onBack,
        onOpenSongs = onOpenSongs,
    )
}

@Composable
fun LibrarySectionScreen(
    section: LibrarySection,
    onBack: () -> Unit,
    onOpenSongs: () -> Unit,
    state: LibraryUiState,
    songs: LazyPagingItems<LibraryRow>,
    albums: LazyPagingItems<Album>,
    artists: LazyPagingItems<Artist>,
    onPlay: (String) -> Unit,
    onPlayNext: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onSort: (SongSort) -> Unit,
    onFolderSort: (FolderSort) -> Unit,
    onTelegramOnly: (Boolean) -> Unit,
    onUnknownOnly: (Boolean) -> Unit = {},
    onHideFolder: (String, String) -> Unit,
    folders: LazyPagingItems<LibraryFolder>,
    onFolder: (String) -> Unit,
    onHiddenItems: () -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    playlistContent: @Composable (
        report: (String) -> Unit,
        notice: @Composable () -> Unit,
        actions: @Composable RowScope.() -> Unit,
    ) -> Unit,
    onGrant: () -> Unit,
    onRetry: () -> Unit,
    onRescan: () -> Unit,
    onCancelScan: () -> Unit,
    foundSongs: Flow<Int>,
    onSettings: () -> Unit,
    resolveSongIndex: suspend (String) -> Int? = { null },
) {
    val playNextMessage = stringResource(R.string.snackbar_play_next)
    val queuedMessage = stringResource(R.string.snackbar_added_to_queue)
    val hiddenMessage = stringResource(R.string.snackbar_hidden)
    val resources = LocalResources.current
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        LaunchedEffect(foundSongs) {
            foundSongs.collect { count ->
                report(resources.getString(R.string.library_scan_found, count))
            }
        }
        LibraryColumn(
            section = section,
            onBack = onBack,
            onOpenSongs = onOpenSongs,
            state = state,
            songs = songs,
            albums = albums,
            artists = artists,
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
            resolveSongIndex = resolveSongIndex,
            onSort = onSort,
            onFolderSort = onFolderSort,
            onTelegramOnly = onTelegramOnly,
            onUnknownOnly = onUnknownOnly,
            onHideFolder = { path, label ->
                onHideFolder(path, label)
                report(hiddenMessage)
            },
            folders = folders,
            onFolder = onFolder,
            onHiddenItems = onHiddenItems,
            onAlbum = onAlbum,
            onArtist = onArtist,
            onGrant = onGrant,
            onRetry = onRetry,
            onRescan = onRescan,
            onCancelScan = onCancelScan,
            onSettings = onSettings,
            report = report,
            playlistContent = playlistContent,
        )
    }
}

@Composable
private fun LibraryColumn(
    section: LibrarySection,
    onBack: () -> Unit,
    onOpenSongs: () -> Unit,
    state: LibraryUiState,
    songs: LazyPagingItems<LibraryRow>,
    albums: LazyPagingItems<Album>,
    artists: LazyPagingItems<Artist>,
    onPlay: (String) -> Unit,
    onPlayNext: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onSort: (SongSort) -> Unit,
    onFolderSort: (FolderSort) -> Unit,
    onTelegramOnly: (Boolean) -> Unit,
    onUnknownOnly: (Boolean) -> Unit = {},
    onHideFolder: (String, String) -> Unit,
    folders: LazyPagingItems<LibraryFolder>,
    onFolder: (String) -> Unit,
    onHiddenItems: () -> Unit,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    onGrant: () -> Unit,
    onRetry: () -> Unit,
    onRescan: () -> Unit,
    onCancelScan: () -> Unit,
    onSettings: () -> Unit,
    report: (String) -> Unit,
    playlistContent: @Composable (
        report: (String) -> Unit,
        notice: @Composable () -> Unit,
        actions: @Composable RowScope.() -> Unit,
    ) -> Unit,
    resolveSongIndex: suspend (String) -> Int? = { null },
) {
    val title = stringResource(section.titleRes)
    val playLabel = stringResource(R.string.action_play_all)
    val songListState = rememberLazyListState()
    val albumListState = rememberLazyListState()
    val artistListState = rememberLazyListState()
    var songListFirst by remember { mutableStateOf(true) }
    LaunchedEffect(state.songSort, state.telegramOnly, state.unknownOnly) {
        val target = songListTargetIndex(songListFirst)
        if (target != null) songListState.scrollToItem(target)
        songListFirst = false
    }
    val ready = state.access == AccessState.Ready
    val unknownTitle = stringResource(R.string.unknown_title)
    val unknownArtist = stringResource(R.string.unknown_artist)
    val unknownAlbum = stringResource(R.string.unknown_album)
    val unknownCredit = stringResource(R.string.credits_unknown)
    val unknownFolder = stringResource(R.string.folder_unknown)
    val internal = stringResource(R.string.settings_internal_storage)
    val notice: @Composable () -> Unit = {
        if (state.scanning) {
            if (state.scanTotal > 0) {
                val fraction = state.scanDone.toFloat() / state.scanTotal.toFloat()
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NavaSpacing.lg),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.scanDone > 0) {
                        stringResource(R.string.library_scanning_songs, state.scanDone)
                    } else if (state.scanTotal > 0) {
                        stringResource(R.string.library_scanning_songs, state.scanTotal)
                    } else {
                        stringResource(R.string.library_scanning_start)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onCancelScan,
                    modifier = Modifier.heightIn(min = NavaSpacing.touch),
                ) {
                    Text(stringResource(R.string.library_scan_cancel))
                }
            }
        }
        if (state.access == AccessState.NeedsPermission) {
            AudioAccessBanner(onAllow = onGrant)
        }
        if (section == LibrarySection.Songs && ready) {
            Row(modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs)) {
                FilterChip(
                    selected = state.telegramOnly,
                    onClick = { onTelegramOnly(!state.telegramOnly) },
                    label = { Text(stringResource(R.string.songs_filter_telegram)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
                FilterChip(
                    selected = state.unknownOnly,
                    onClick = { onUnknownOnly(!state.unknownOnly) },
                    label = { Text(stringResource(R.string.songs_filter_unknown)) },
                    modifier = Modifier.padding(start = NavaSpacing.sm),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
    }
    val barActions: @Composable RowScope.() -> Unit = {
        if (section == LibrarySection.Songs && ready) {
            SongSortMenu(state.songSort, onSort)
        }
        if (section == LibrarySection.Folders && ready) {
            FolderSortMenu(state.folderSort, onFolderSort)
        }
        if (ready) {
            LibraryMenu(
                showHidden = section == LibrarySection.Folders,
                onHidden = onHiddenItems,
                onRescan = onRescan,
            )
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.nav_settings))
        }
    }
    when (section) {
        LibrarySection.Playlists -> playlistContent(report, notice, barActions)
        LibrarySection.Folders -> FolderList(
            folders = folders,
            onFolder = onFolder,
            onHide = onHideFolder,
            onMessage = report,
            onRescan = onRescan,
            onSettings = onSettings,
            title = title,
            onBack = onBack,
            notice = notice,
            actions = barActions,
            playEnabled = ready,
            playDescription = playLabel,
            onPlayAll = onPlayAll,
        )
        else -> {
            val pageCount = when (section) {
                LibrarySection.Albums -> albums.itemCount
                LibrarySection.Artists -> artists.itemCount
                else -> songs.itemCount
            }
            val pageRefresh = when (section) {
                LibrarySection.Albums -> albums.loadState.refresh
                LibrarySection.Artists -> artists.loadState.refresh
                else -> songs.loadState.refresh
            }
            val pageRetry: () -> Unit = when (section) {
                LibrarySection.Albums -> albums::retry
                LibrarySection.Artists -> artists::retry
                else -> songs::retry
            }
            val idleEmpty = pageCount == 0 && pageRefresh is LoadState.NotLoading
            val waiting = pageCount == 0 && (state.loading || pageRefresh is LoadState.Loading)
            val labels = when (section) {
                LibrarySection.Albums -> pagingTitles(albums) { it.title }
                LibrarySection.Artists -> pagingTitles(artists) { it.name }
                else -> pagingTitles(songs) { it.copy.title }
            }
            val listState = when (section) {
                LibrarySection.Albums -> albumListState
                LibrarySection.Artists -> artistListState
                else -> songListState
            }
            val playingId = if (section == LibrarySection.Songs) LocalPlayingArt.current.copyId else null
            val playingIndex = rememberCopyIndex(playingId, resolveSongIndex, state.songSort)
            val headerAlbum = when (section) {
                LibrarySection.Songs -> if (songs.itemCount > 0) songs.peek(0)?.mediaStoreAlbumId else null
                LibrarySection.Albums -> if (albums.itemCount > 0) albums.peek(0)?.mediaStoreAlbumId else null
                else -> null
            }
            val headerMedia = if (section == LibrarySection.Songs && songs.itemCount > 0) {
                songs.peek(0)?.mediaStoreId
            } else {
                null
            }
            val pageBody: @Composable () -> Unit = {
                ListPage(
                    title = title,
                    onBack = onBack,
                    albumId = headerAlbum,
                    mediaStoreId = headerMedia,
                    playEnabled = ready && pageCount > 0,
                    playDescription = playLabel,
                    onPlay = { onPlayAll(false) },
                    onShuffle = { onPlayAll(true) },
                    labels = if (idleEmpty || waiting) emptyList() else labels,
                    listState = listState,
                    belowBar = notice,
                    actions = barActions,
                    overlay = {
                        if (section == LibrarySection.Songs) {
                            JumpToNowPlayingButton(
                                listState = listState,
                                targetIndex = playingIndex?.let { listContentIndex(it) },
                                itemCount = { songs.itemCount + LIST_PAGE_HEADER_ITEMS },
                                modifier = Modifier.align(Alignment.BottomEnd),
                            )
                        }
                    },
                ) {
                    when {
                        state.access == AccessState.NeedsPermission -> item(key = "permission", contentType = "status") {
                            StatusMessage(
                                title = stringResource(R.string.empty_permission_title),
                                body = stringResource(R.string.empty_permission_body),
                                icon = Icons.Filled.MusicOff,
                                modifier = Modifier.fillMaxWidth(),
                                action = stringResource(R.string.permission_allow),
                                onAction = onGrant,
                            )
                        }
                        state.scanFailed && !state.scanning && idleEmpty -> item(key = "scan-error", contentType = "status") {
                            StatusMessage(
                                title = stringResource(R.string.state_library_error_title),
                                body = stringResource(R.string.state_library_error_body),
                                icon = Icons.Filled.Error,
                                modifier = Modifier.fillMaxWidth(),
                                action = stringResource(R.string.action_retry),
                                onAction = onRetry,
                            )
                        }
                        pageCount == 0 && pageRefresh is LoadState.Error ->
                            item(key = "page-error", contentType = "status") {
                                StatusMessage(
                                    title = stringResource(R.string.state_page_error_title),
                                    body = stringResource(R.string.state_page_error_body),
                                    icon = Icons.Filled.Error,
                                    modifier = Modifier.fillMaxWidth(),
                                    action = stringResource(R.string.action_retry),
                                    onAction = pageRetry,
                                )
                            }
                        waiting && !state.scanning -> item(key = "loading", contentType = "loading") {
                            SkeletonLines(modifier = Modifier.fillMaxWidth())
                        }
                        section == LibrarySection.Songs && idleEmpty && !state.scanning ->
                            item(key = "empty-songs", contentType = "status") {
                                StatusMessage(
                                    title = stringResource(R.string.empty_library_title),
                                    body = stringResource(R.string.empty_library_body),
                                    icon = Icons.Filled.MusicNote,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        section == LibrarySection.Albums && idleEmpty && !state.scanning ->
                            item(key = "empty-albums", contentType = "status") {
                                StatusMessage(
                                    title = stringResource(R.string.empty_albums_title),
                                    body = stringResource(R.string.empty_albums_body),
                                    icon = Icons.Filled.Album,
                                    modifier = Modifier.fillMaxWidth(),
                                    action = stringResource(R.string.action_show_songs),
                                    onAction = onOpenSongs,
                                )
                            }
                        section == LibrarySection.Artists && idleEmpty && !state.scanning ->
                            item(key = "empty-artists", contentType = "status") {
                                StatusMessage(
                                    title = stringResource(R.string.empty_artists_title),
                                    body = stringResource(R.string.empty_artists_body),
                                    icon = Icons.Filled.Person,
                                    modifier = Modifier.fillMaxWidth(),
                                    action = stringResource(R.string.action_show_songs),
                                    onAction = onOpenSongs,
                                )
                            }
                        section == LibrarySection.Albums -> albumRows(
                            albums,
                            onAlbum,
                            unknownAlbum,
                            unknownArtist,
                            unknownCredit,
                        )
                        section == LibrarySection.Artists -> artistRows(
                            artists,
                            onArtist,
                            unknownArtist,
                            unknownCredit,
                        )
                        else -> songRows(
                            songs,
                            onPlay,
                            onPlayNext,
                            onAddToQueue,
                            state.songSort,
                            unknownTitle,
                            unknownArtist,
                            unknownCredit,
                            unknownFolder,
                            internal,
                        )
                    }
                }
            }
            if (section == LibrarySection.Songs) {
                PullToRefreshBox(
                    isRefreshing = state.scanning,
                    onRefresh = onRetry,
                    modifier = Modifier.fillMaxSize(),
                ) { pageBody() }
            } else {
                pageBody()
            }
        }
    }
}

private fun LazyListScope.songRows(
    songs: LazyPagingItems<LibraryRow>,
    onPlay: (String) -> Unit,
    onPlayNext: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    songSort: SongSort,
    unknownTitle: String,
    unknownArtist: String,
    unknownCredit: String,
    unknownFolder: String,
    internal: String,
) {
    val grouped = songSort.field == SongSortField.Folder
    items(
        count = songs.itemCount,
        key = { index -> songs.peek(index)?.copy?.id?.value ?: "song-$index" },
        contentType = { _ -> "song" },
    ) { index ->
        val row = songs[index] ?: return@items
        val openSong = rememberLibraryTrackOpen(
            row = row,
            onPlayNext = { onPlayNext(row.copy.id.value) },
            onAddToQueue = { onAddToQueue(row.copy.id.value) },
        )
        if (grouped && startsFolderGroup(if (index == 0) null else songs.peek(index - 1), row, index == 0)) {
            val group = folderGroupTitle(songFolder(row), internal).ifBlank { unknownFolder }
            Text(
                text = isolate(group),
                modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
                style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TrackRow(
            modifier = navaItemPlacement(),
            selected = row.copy.id.value == LocalPlayingArt.current.copyId,
            title = row.copy.title.ifBlank { unknownTitle },
            artist = creditLabel(row.copy.artists.joinToString(), unknownCredit, unknownArtist),
            durationMs = row.copy.durationMs,
            albumId = row.mediaStoreAlbumId,
            mediaStoreId = row.mediaStoreId,
            sourceLabel = trackSourceLabel(row.copy.source, row.documentUri),
            onClick = { onPlay(row.copy.id.value) },
            onLongClick = openSong,
            trailing = { TrackMenuButton(openSong) },
            swipe = row.toSongSwipe(),
        )
    }
    item(key = "songs-append", contentType = "append") {
        PagingAppend(songs.loadState.append, songs::retry)
    }
}

@Composable
internal fun SongPlayActions(onPlayAll: (Boolean) -> Unit) {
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

private fun LazyListScope.artistRows(
    artists: LazyPagingItems<Artist>,
    onArtist: (String) -> Unit,
    unknownArtist: String,
    unknownCredit: String,
) {
    items(
        count = artists.itemCount,
        key = { index -> artists.peek(index)?.id?.value ?: "artist-$index" },
        contentType = { _ -> "artist" },
    ) { index ->
        val artist = artists[index] ?: return@items
        TrackRow(
            modifier = navaItemPlacement(),
            title = creditLabel(artist.name, unknownCredit, unknownArtist),
            artist = pluralStringResource(R.plurals.song_count, artist.trackCount, artist.trackCount),
            durationMs = null,
            onClick = { onArtist(artist.id.value) },
        )
    }
    item(key = "artists-append", contentType = "append") {
        PagingAppend(artists.loadState.append, artists::retry)
    }
}

private fun LazyListScope.albumRows(
    albums: LazyPagingItems<Album>,
    onAlbum: (String) -> Unit,
    unknownAlbum: String,
    unknownArtist: String,
    unknownCredit: String,
) {
    items(
        count = albums.itemCount,
        key = { index -> albums.peek(index)?.id?.value ?: "album-$index" },
        contentType = { _ -> "album" },
    ) { index ->
        val album = albums[index] ?: return@items
        TrackRow(
            modifier = navaItemPlacement(),
            title = creditLabel(album.title, unknownCredit, unknownAlbum),
            artist = creditLabel(album.artistName, unknownCredit, unknownArtist),
            durationMs = null,
            albumId = album.mediaStoreAlbumId,
            onClick = { onAlbum(album.id.value) },
        )
    }
    item(key = "albums-append", contentType = "append") {
        PagingAppend(albums.loadState.append, albums::retry)
    }
}

@Composable
private fun PagingAppend(append: LoadState, onRetry: () -> Unit) {
    when (append) {
        is LoadState.Loading -> SkeletonLines(rows = 2, modifier = Modifier.fillMaxWidth())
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
    GlassSortMenu(
        options = SongSortField.entries.map { field ->
            GlassSortChoice(field.name, stringResource(field.label()))
        },
        selectedId = sort.field.name,
        descending = sort.descending,
        onSelect = { id ->
            val field = SongSortField.valueOf(id)
            if (field != sort.field) onSort(sort.copy(field = field))
        },
        onToggleDirection = { onSort(sort.copy(descending = !sort.descending)) },
    )
}

private fun SongSortField.label(): Int = when (this) {
    SongSortField.Title -> R.string.sort_title
    SongSortField.Artist -> R.string.sort_artist
    SongSortField.Album -> R.string.sort_album
    SongSortField.DateAdded -> R.string.sort_date_added
    SongSortField.PlayCount -> R.string.sort_play_count
    SongSortField.Duration -> R.string.sort_duration
    SongSortField.LastPlayed -> R.string.sort_last_played
    SongSortField.FileName -> R.string.sort_file_name
    SongSortField.Folder -> R.string.sort_folder
}

@Composable
private fun FolderSortMenu(sort: FolderSort, onSort: (FolderSort) -> Unit) {
    GlassSortMenu(
        options = FolderSort.entries.map { field ->
            GlassSortChoice(field.name, stringResource(field.label()))
        },
        selectedId = sort.name,
        descending = false,
        showDirection = false,
        onSelect = { id -> onSort(FolderSort.valueOf(id)) },
        onToggleDirection = {},
    )
}

@Composable
private fun LibraryMenu(showHidden: Boolean, onHidden: () -> Unit, onRescan: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.library_menu))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.library_rescan)) },
                onClick = {
                    open = false
                    onRescan()
                },
            )
            if (showHidden) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.hidden_items_title)) },
                    onClick = {
                        open = false
                        onHidden()
                    },
                )
            }
        }
    }
}

private fun FolderSort.label(): Int = when (this) {
    FolderSort.NameAsc -> R.string.sort_name_az
    FolderSort.NameDesc -> R.string.sort_name_za
    FolderSort.SongCount -> R.string.sort_song_count
    FolderSort.RecentlyAdded -> R.string.playlist_recently_added
}

@Composable
private fun FolderList(
    folders: LazyPagingItems<LibraryFolder>,
    onFolder: (String) -> Unit,
    onHide: (String, String) -> Unit,
    onMessage: (String) -> Unit,
    onRescan: () -> Unit,
    onSettings: () -> Unit,
    title: String,
    onBack: () -> Unit,
    notice: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    playEnabled: Boolean,
    playDescription: String,
    onPlayAll: (Boolean) -> Unit,
) {
    val koin = remember { GlobalContext.get() }
    val pinsRepo = remember { koin.get<PinnedFolderRepository>() }
    val pinned by remember(pinsRepo) {
        pinsRepo.observe().map { rows -> rows.associateBy { it.key } }
    }.collectAsStateWithLifecycle(emptyMap())
    val scope = rememberCoroutineScope()
    val pinShortcut = rememberPinShortcut(onMessage)
    val internal = stringResource(R.string.settings_internal_storage)
    val excludedMessage = stringResource(R.string.snackbar_folder_excluded)
    val settings = remember { koin.getOrNull<SettingsRepository>() }
    val repository = remember { koin.getOrNull<LibraryRepository>() }
    val player = remember { koin.getOrNull<PlayerController>() }
    val telegram = stringResource(R.string.library_telegram)
    val folderLabels = pagingTitles(folders) { it.name }
    val cover = if (folders.itemCount > 0) folders.peek(0)?.covers?.firstOrNull() else null
    ListPage(
        title = title,
        onBack = onBack,
        albumId = cover?.albumId,
        mediaStoreId = cover?.mediaStoreId,
        playEnabled = playEnabled && folders.itemCount > 0,
        playDescription = playDescription,
        onPlay = { onPlayAll(false) },
        onShuffle = { onPlayAll(true) },
        labels = listOf(telegram) + folderLabels,
        belowBar = notice,
        actions = actions,
    ) {
        item(key = TELEGRAM_SECTION_ID, contentType = "telegram") {
            TelegramFolderRow(onClick = { onFolder(TELEGRAM_SECTION_ID) })
        }
        items(
            count = folders.itemCount,
            key = { index -> folders.peek(index)?.path ?: "folder-$index" },
            contentType = { "folder" },
        ) { index ->
            val folder = folders[index] ?: return@items
            val pin = pinned[folder.path]
            FolderRow(
                folder,
                folderSecondary(folder.path, internal),
                pinned = pin != null,
                onClick = { onFolder(folder.path) },
                onHide = { onHide(folder.path, folder.name) },
                onPin = {
                    scope.launch { pinsRepo.pin(folder.path, PinnedFolderKind.Local, folder.name) }
                },
                onUnpin = { scope.launch { pinsRepo.unpin(folder.path) } },
                onAddToHome = {
                    pinShortcut(
                        manualShortcutId(folder.path),
                        folder.name,
                        folderShortcutUri(folder.path),
                        folder.covers.mapNotNull { it.albumId },
                    )
                },
                onPlay = {
                    scope.launch {
                        val repo = repository ?: return@launch
                        val pl = player ?: return@launch
                        val s = settings ?: return@launch
                        playPinnedFolder(repo, pl, s, folder.path, PinnedFolderKind.Local, false)
                    }
                },
                onShuffle = {
                    scope.launch {
                        val repo = repository ?: return@launch
                        val pl = player ?: return@launch
                        val s = settings ?: return@launch
                        playPinnedFolder(repo, pl, s, folder.path, PinnedFolderKind.Local, true)
                    }
                },
                onExclude = {
                    scope.launch {
                        val s = settings ?: return@launch
                        val current = s.libraryScan.first()
                        s.setLibraryScan(applyFolderInclusion(current, folder.path, FolderInclusion.Excluded))
                        onMessage(excludedMessage)
                        onRescan()
                    }
                },
                onFolderSettings = onSettings,
            )
        }
        if (folders.itemCount == 0 && folders.loadState.refresh is LoadState.NotLoading) {
            item(key = "folders-empty", contentType = "empty") {
                Column(modifier = Modifier.padding(NavaSpacing.lg)) {
                    Text(
                        text = stringResource(R.string.empty_folders_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.empty_folders_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TelegramFolderRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
    ) {
        Icon(
            Icons.Filled.Forum,
            contentDescription = null,
            modifier = Modifier.size(NavaSpacing.touch),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.library_telegram),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FolderRow(
    folder: LibraryFolder,
    secondary: String,
    pinned: Boolean,
    onClick: () -> Unit,
    onHide: () -> Unit,
    onPin: () -> Unit,
    onUnpin: () -> Unit,
    onAddToHome: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onExclude: () -> Unit,
    onFolderSettings: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = { menu = true })
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
    ) {
        FolderArtwork(folder.covers, Modifier.size(NavaSpacing.touch))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = isolate(folder.name),
                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (secondary.isNotBlank()) {
                Text(
                    text = isolate(secondary),
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = pluralStringResource(R.plurals.song_count, folder.songCount, folder.songCount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(onClick = { menu = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_song_menu))
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_play)) },
                onClick = {
                    menu = false
                    onPlay()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_shuffle)) },
                onClick = {
                    menu = false
                    onShuffle()
                },
            )
            PinMenuItems(
                pinned = pinned,
                onPin = onPin,
                onUnpin = onUnpin,
                onAddToHome = onAddToHome,
                onDismiss = { menu = false },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_hide)) },
                onClick = {
                    menu = false
                    onHide()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_exclude_folder)) },
                onClick = {
                    menu = false
                    onExclude()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_folder_settings)) },
                onClick = {
                    menu = false
                    onFolderSettings()
                },
            )
        }
    }
}

@Composable
internal fun FolderArtwork(covers: List<FolderCover>, modifier: Modifier) {
    when {
        covers.isEmpty() -> ArtworkPlaceholder(modifier)
        covers.size == 1 -> AlbumArt(
            albumId = covers[0].albumId,
            modifier = modifier,
            mediaStoreId = covers[0].mediaStoreId,
        )
        else -> Column(modifier.clip(RoundedCornerShape(NavaRadius.medium))) {
            for (row in 0..1) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (column in 0..1) {
                        val cover = covers.getOrNull(row * 2 + column)
                        val cell = Modifier.weight(1f).fillMaxHeight()
                        if (cover == null) {
                            ArtworkPlaceholder(cell, corner = 0.dp)
                        } else {
                            AlbumArt(
                                albumId = cover.albumId,
                                modifier = cell,
                                corner = 0.dp,
                                mediaStoreId = cover.mediaStoreId,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** First composition keeps a restored scroll index. A later sort or filter change jumps to 0. */
internal fun songListTargetIndex(firstComposition: Boolean): Int? =
    if (firstComposition) null else 0
