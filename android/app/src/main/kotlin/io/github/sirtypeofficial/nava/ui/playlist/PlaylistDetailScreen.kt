// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.ListSort
import io.github.sirtypeofficial.nava.library.ListSortKeys
import io.github.sirtypeofficial.nava.library.manualShortcutId
import io.github.sirtypeofficial.nava.library.PlayStatsRepository
import io.github.sirtypeofficial.nava.library.playlistShortcutUri
import io.github.sirtypeofficial.nava.shortcuts.rememberPinShortcut
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.ui.components.JumpToNowPlayingButton
import io.github.sirtypeofficial.nava.ui.components.SortSheetButton
import io.github.sirtypeofficial.nava.ui.components.LIST_PAGE_HEADER_ITEMS
import io.github.sirtypeofficial.nava.ui.components.ListPage
import io.github.sirtypeofficial.nava.ui.components.LocalPlayingArt
import io.github.sirtypeofficial.nava.ui.components.pagingTitles
import io.github.sirtypeofficial.nava.ui.components.rememberCopyIndex
import io.github.sirtypeofficial.nava.ui.components.DetailTopBar
import io.github.sirtypeofficial.nava.ui.components.ReorderableLazyList
import io.github.sirtypeofficial.nava.ui.components.RoundPlayShuffle
import io.github.sirtypeofficial.nava.ui.components.listContentIndex
import io.github.sirtypeofficial.nava.ui.components.SkeletonLines
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import io.github.sirtypeofficial.nava.ui.components.TrackContextExtra
import io.github.sirtypeofficial.nava.ui.components.TrackFileFacts
import io.github.sirtypeofficial.nava.ui.components.TrackMenuButton
import io.github.sirtypeofficial.nava.ui.components.SongSwipeTarget
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.TrackRowKind
import io.github.sirtypeofficial.nava.ui.components.navaItemPlacement
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.components.rememberTrackOpen
import io.github.sirtypeofficial.nava.ui.components.trackContextRequest
import io.github.sirtypeofficial.nava.ui.format.isolate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.ui.library.toListSort
import io.github.sirtypeofficial.nava.ui.library.toSongSort
import io.github.sirtypeofficial.nava.ui.library.toSortable
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import org.koin.core.context.GlobalContext

@Composable
fun PlaylistDetailRoute(
    playlistId: String?,
    smart: SmartList?,
    onBack: () -> Unit,
    autoPlay: Boolean = false,
) {
    val koin = remember { GlobalContext.get() }
    val settings = koin.get<SettingsRepository>()
    val repository = koin.get<LibraryRepository>()
    val playStats = koin.get<PlayStatsRepository>()
    val sortKey = when {
        smart != null -> ListSortKeys.smart(smart.route)
        !playlistId.isNullOrBlank() -> ListSortKeys.playlist(playlistId)
        else -> "playlist:"
    }
    val songFacts = remember(repository, playStats) {
        combine(repository.observeSongs(), playStats.observeStats()) { rows, stats ->
            rows.associate { it.copy.id.value to it.toSortable(stats) }
        }
    }
    val sort by settings.listSort(sortKey).collectAsStateWithLifecycle(null)
    val viewModel = viewModel(key = playlistId ?: smart?.route ?: "missing") {
        PlaylistDetailViewModel(
            playlistId = playlistId,
            smart = smart,
            playlists = koin.get(),
            queries = RoomSmartPlaylistSource(koin.get(), picks = { settings.searchPicks.first() }),
            player = koin.get(),
            ioDispatcher = koin.get<NavaDispatchers>().io,
            hiddenCopyIds = { repository.hiddenCopyIds() },
            statsChanges = playStats.observeStats(),
            trackSort = settings.listSort(sortKey),
            songFacts = songFacts,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var played by rememberSaveable(playlistId) { mutableStateOf(false) }
    LaunchedEffect(playlistId, autoPlay) {
        if (autoPlay && playlistId != null && !played) {
            played = true
            viewModel.playAll(false)
        }
    }
    val tracks = viewModel.tracks.collectAsLazyPagingItems()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel, smart) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && smart != null) viewModel.reload()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingExport by remember { mutableStateOf<String?>(null) }
    val exportWritten = stringResource(R.string.snackbar_export_written)
    val exportFailed = stringResource(R.string.snackbar_export_failed)
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val pinShortcut = rememberPinShortcut(report)
        val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
            val text = pendingExport
            pendingExport = null
            if (uri == null || text == null) return@rememberLauncherForActivityResult
            scope.launch(Dispatchers.IO) {
                val ok = PlaylistFiles.write(context.contentResolver, uri, text)
                withContext(Dispatchers.Main) { report(if (ok) exportWritten else exportFailed) }
            }
        }
        PlaylistDetailScreen(
            state = state,
            tracks = tracks,
            onBack = onBack,
            onPlay = viewModel::playCopy,
            onPlayAll = viewModel::playAll,
            onPlayNext = viewModel::playNext,
            onAddToQueue = viewModel::addToQueue,
            onRemove = viewModel::remove,
            onMoveUp = viewModel::moveUp,
            onMoveDown = viewModel::moveDown,
            onMove = viewModel::move,
            onBeginEdit = viewModel::beginEdit,
            onEndEdit = viewModel::endEdit,
            onRename = viewModel::rename,
            onDelete = viewModel::delete,
            onBeginNaming = viewModel::beginNaming,
            copyIndex = viewModel::indexOfCopy,
            onAddToHome = {
                val id = playlistId ?: return@PlaylistDetailScreen
                pinShortcut(
                    manualShortcutId(id),
                    state.title.ifBlank { id },
                    playlistShortcutUri(id),
                    listOfNotNull(tracks.peek(0)?.mediaStoreAlbumId),
                )
            },
            onExport = {
                scope.launch {
                    val text = viewModel.export() ?: return@launch
                    pendingExport = text
                    exportLauncher.launch("${state.title}.m3u")
                }
            },
            nameError = state.nameError,
            nameSaved = state.nameSaved,
            onNameSaved = viewModel::consumeNameSaved,
            sort = sort,
            onSort = { chosen ->
                scope.launch { settings.setListSort(sortKey, chosen.toSongSort()) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistDetailScreen(
    state: PlaylistDetailUiState,
    tracks: LazyPagingItems<PlaylistSongUi>,
    onBack: () -> Unit,
    onPlay: (String) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onPlayNext: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onRemove: (Int) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onBeginEdit: () -> Unit,
    onEndEdit: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onBeginNaming: () -> Unit,
    onExport: () -> Unit,
    onAddToHome: () -> Unit,
    nameError: Boolean,
    nameSaved: Boolean,
    onNameSaved: () -> Unit,
    copyIndex: suspend (String) -> Int? = { null },
    sort: SongSort? = null,
    onSort: (ListSort) -> Unit = {},
) {
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    LaunchedEffect(nameSaved) {
        if (nameSaved) {
            renaming = false
            onNameSaved()
        }
    }
    val smart = state.smart
    val title = when {
        smart != null -> smartTitle(smart)
        state.title.isNotBlank() -> state.title
        state.missing -> stringResource(R.string.playlist_missing)
        else -> stringResource(R.string.library_tab_playlists)
    }
    val listState = rememberLazyListState()
    val refresh = tracks.loadState.refresh
    val canPlay = if (state.editing) state.editSongs.isNotEmpty() else tracks.itemCount > 0
    val coverAlbum = if (state.editing) {
        state.editSongs.firstOrNull()?.mediaStoreAlbumId
    } else if (tracks.itemCount > 0) {
        tracks.peek(0)?.mediaStoreAlbumId
    } else {
        null
    }
    val barTitle = isolate(title)
    val playLabel = stringResource(R.string.action_play_all)
    val emptyTitle = state.smart?.let { stringResource(it.emptyTitleRes()) } ?: stringResource(R.string.empty_playlist_title)
    val emptyBody = state.smart?.let { stringResource(it.emptyBodyRes()) } ?: stringResource(R.string.empty_playlist_body)
    val labels = pagingTitles(tracks) { it.title }
    val pageActions: @Composable RowScope.() -> Unit = {
        if (!state.editing) {
            SortSheetButton(
                sort = (sort ?: SongSort()).toListSort(),
                onSort = onSort,
            )
        }
        if (state.editing) {
            TextButton(onClick = onEndEdit) { Text(stringResource(R.string.action_done)) }
        } else if (state.editable) {
            TextButton(onClick = onBeginEdit) { Text(stringResource(R.string.action_reorder)) }
        }
        if (state.editable) {
            DetailMenu(
                onRename = {
                    onBeginNaming()
                    renaming = true
                },
                onExport = onExport,
                onAddToHome = onAddToHome,
                onDelete = { deleting = true },
            )
        }
    }
    if (state.editing) {
        Column(modifier = Modifier.fillMaxSize()) {
            DetailTopBar(
                title = barTitle,
                showTitle = true,
                onBack = onBack,
                actions = pageActions,
            )
            RoundPlayShuffle(
                enabled = canPlay,
                playDescription = playLabel,
                onPlay = { onPlayAll(false) },
                onShuffle = { onPlayAll(true) },
                modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
            )
            ReorderableLazyList(
                items = state.editSongs,
                key = { it.copyId },
                onMove = onMove,
                modifier = Modifier.weight(1f),
            ) { index, song, dragHandle ->
                PlaylistSongRow(
                    song = song,
                    index = index,
                    lastIndex = state.editSongs.lastIndex,
                    dragHandle = dragHandle,
                    allowRemove = true,
                    onPlay = { onPlay(song.copyId) },
                    onPlayNext = { onPlayNext(song.copyId) },
                    onAddToQueue = { onAddToQueue(song.copyId) },
                    onMoveUp = { onMoveUp(song.position) },
                    onMoveDown = { onMoveDown(song.position) },
                    onRemove = { onRemove(song.position) },
                )
            }
        }
    } else {
        val playingId = LocalPlayingArt.current.copyId
        val contentIndex = rememberCopyIndex(playingId, copyIndex)
        val target = contentIndex?.let { listContentIndex(it) }
        val ready = !state.missing && tracks.itemCount > 0
        ListPage(
            title = title,
            onBack = onBack,
            albumId = coverAlbum,
            playEnabled = canPlay,
            playDescription = playLabel,
            onPlay = if (state.missing) null else {
                { onPlayAll(false) }
            },
            onShuffle = if (state.missing) null else {
                { onPlayAll(true) }
            },
            labels = if (ready) labels else emptyList(),
            listState = listState,
            actions = pageActions,
            overlay = {
                JumpToNowPlayingButton(
                    listState = listState,
                    targetIndex = target,
                    itemCount = { tracks.itemCount + LIST_PAGE_HEADER_ITEMS },
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            },
        ) {
            when {
                state.missing -> item(key = "missing", contentType = "missing") {
                    StatusMessage(
                        title = stringResource(R.string.playlist_missing),
                        body = stringResource(R.string.playlist_missing_hint),
                        icon = Icons.Filled.Error,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                tracks.itemCount == 0 && (state.loading || refresh is LoadState.Loading) ->
                    item(key = "loading", contentType = "loading") {
                        SkeletonLines(modifier = Modifier.fillMaxWidth())
                    }
                tracks.itemCount == 0 && refresh is LoadState.Error -> item(key = "error", contentType = "error") {
                    StatusMessage(
                        title = stringResource(R.string.state_page_error_title),
                        body = stringResource(R.string.state_page_error_body),
                        icon = Icons.Filled.Error,
                        modifier = Modifier.fillMaxWidth(),
                        action = stringResource(R.string.action_retry),
                        onAction = tracks::retry,
                    )
                }
                tracks.itemCount == 0 -> item(key = "empty", contentType = "empty") {
                    StatusMessage(
                        title = emptyTitle,
                        body = emptyBody,
                        icon = Icons.Filled.QueueMusic,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                else -> {
                    items(
                        count = tracks.itemCount,
                        key = { index -> tracks.peek(index)?.copyId ?: "song-$index" },
                        contentType = { _ -> "song" },
                    ) { index ->
                        val song = tracks[index] ?: return@items
                        PlaylistSongRow(
                            song = song,
                            index = index,
                            lastIndex = tracks.itemCount - 1,
                            placement = navaItemPlacement(),
                            dragHandle = null,
                            allowRemove = state.editable,
                            onPlay = { onPlay(song.copyId) },
                            onPlayNext = { onPlayNext(song.copyId) },
                            onAddToQueue = { onAddToQueue(song.copyId) },
                            onMoveUp = { onMoveUp(song.position) },
                            onMoveDown = { onMoveDown(song.position) },
                            onRemove = { onRemove(song.position) },
                        )
                    }
                    item(key = "songs-append", contentType = "append") {
                        PlaylistPagingAppend(tracks.loadState.append, tracks::retry)
                    }
                }
            }
        }
    }
    if (renaming) {
        PlaylistNameDialog(
            title = stringResource(R.string.action_rename),
            confirmLabel = stringResource(R.string.action_rename),
            initial = state.title,
            error = nameError,
            onDismiss = { renaming = false },
            onConfirm = onRename,
        )
    }
    if (deleting) {
        ConfirmDeleteDialog(
            onDismiss = { deleting = false },
            onConfirm = {
                deleting = false
                onDelete()
            },
        )
    }
}

@Composable
private fun PlaylistSongRow(
    song: PlaylistSongUi,
    index: Int,
    lastIndex: Int,
    dragHandle: Modifier?,
    allowRemove: Boolean,
    placement: Modifier = Modifier,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val actions = LocalSongActions.current
    val telegram = song.source == FavoriteSource.Telegram
    val moveUp = stringResource(R.string.action_move_up)
    val moveDown = stringResource(R.string.action_move_down)
    val remove = stringResource(R.string.action_remove_from_playlist)
    val extras = buildList {
        if (dragHandle != null) {
            add(TrackContextExtra(moveUp, enabled = index > 0, onClick = onMoveUp))
            add(TrackContextExtra(moveDown, enabled = index < lastIndex, onClick = onMoveDown))
        }
        if (allowRemove) add(TrackContextExtra(remove, onClick = onRemove))
    }
    val openSong = rememberTrackOpen(
        trackContextRequest(
            title = song.title,
            artist = "",
            copyId = song.copyId,
            kind = if (telegram) TrackRowKind.TelegramRemote else TrackRowKind.Local,
            favorite = actions?.isFavorite(song.clusterKey) == true,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            mediaStoreAlbumId = song.mediaStoreAlbumId,
            mediaStoreId = song.mediaStoreId,
            file = TrackFileFacts(source = if (telegram) SourceKind.Telegram else SourceKind.MediaStore),
            onAddToPlaylist = actions?.let { controller -> { controller.open(CopyId(song.copyId)) } },
            onFavorite = actions?.let { controller -> { controller.toggle(song.clusterKey, song.source) } },
            extras = extras,
        ),
    )
    Row(modifier = placement.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (dragHandle != null) {
            Icon(
                imageVector = Icons.Filled.DragIndicator,
                contentDescription = stringResource(R.string.action_reorder),
                modifier = dragHandle.size(NavaSpacing.touch).padding(NavaSpacing.md),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TrackRow(
            title = song.title.ifBlank { stringResource(R.string.unknown_title) },
            artist = "",
            durationMs = song.durationMs,
            onClick = onPlay,
            onLongClick = openSong,
            modifier = Modifier.weight(1f),
            selected = song.copyId == LocalPlayingArt.current.copyId,
            albumId = song.mediaStoreAlbumId,
            mediaStoreId = song.mediaStoreId,
            trailing = { TrackMenuButton(openSong) },
            swipe = SongSwipeTarget(
                copyId = song.copyId,
                clusterKey = song.clusterKey,
                favoriteSource = song.source,
                mediaStoreId = song.mediaStoreId,
                label = song.title,
                reorderMode = dragHandle != null,
            ),
        )
    }
}

@Composable
private fun PlaylistPagingAppend(append: LoadState, onRetry: () -> Unit) {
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
private fun DetailMenu(
    onRename: () -> Unit,
    onExport: () -> Unit,
    onAddToHome: () -> Unit,
    onDelete: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_playlist_menu))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_rename)) },
                onClick = {
                    open = false
                    onRename()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_export_m3u)) },
                onClick = {
                    open = false
                    onExport()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_add_to_home)) },
                onClick = {
                    open = false
                    onAddToHome()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_delete)) },
                onClick = {
                    open = false
                    onDelete()
                },
            )
        }
    }
}
