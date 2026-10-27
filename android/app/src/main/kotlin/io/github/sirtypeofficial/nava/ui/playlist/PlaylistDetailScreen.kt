// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.ui.components.ReorderableLazyList
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.format.isolate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

@Composable
fun PlaylistDetailRoute(
    playlistId: String?,
    smart: SmartList?,
    onBack: () -> Unit,
) {
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel(key = playlistId ?: smart?.route ?: "missing") {
        PlaylistDetailViewModel(
            playlistId = playlistId,
            smart = smart,
            playlists = koin.get(),
            queries = RoomSmartPlaylistSource(koin.get()),
            player = koin.get(),
            ioDispatcher = koin.get<NavaDispatchers>().io,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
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
            onBack = onBack,
            onPlayAt = viewModel::playAt,
            onPlayAll = viewModel::playAll,
            onPlayNext = viewModel::playNext,
            onAddToQueue = viewModel::addToQueue,
            onRemove = viewModel::remove,
            onMoveUp = viewModel::moveUp,
            onMoveDown = viewModel::moveDown,
            onMove = viewModel::move,
            onRename = viewModel::rename,
            onDelete = viewModel::delete,
            onBeginNaming = viewModel::beginNaming,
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
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistDetailScreen(
    state: PlaylistDetailUiState,
    onBack: () -> Unit,
    onPlayAt: (Int) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onBeginNaming: () -> Unit,
    onExport: () -> Unit,
    nameError: Boolean,
    nameSaved: Boolean,
    onNameSaved: () -> Unit,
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
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = isolate(title),
                    style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Content),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.heightIn(min = NavaSpacing.touch)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
            actions = {
                if (state.editable) {
                    DetailMenu(
                        onRename = {
                            onBeginNaming()
                            renaming = true
                        },
                        onExport = onExport,
                        onDelete = { deleting = true },
                    )
                }
            },
        )
        when {
            state.loading -> StatusMessage(
                title = stringResource(R.string.state_loading_title),
                body = stringResource(R.string.state_loading_body),
                icon = Icons.Filled.QueueMusic,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                loading = true,
            )
            state.missing -> StatusMessage(
                title = stringResource(R.string.playlist_missing),
                body = stringResource(R.string.playlist_missing_hint),
                icon = Icons.Filled.Error,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            else -> {
                PlayActions(
                    enabled = state.songs.isNotEmpty(),
                    onPlayAll = { onPlayAll(false) },
                    onShuffle = { onPlayAll(true) },
                )
                if (state.songs.isEmpty()) {
                    val emptyTitle = state.smart?.let { stringResource(it.emptyTitleRes()) } ?: stringResource(R.string.empty_playlist_title)
                    val emptyBody = state.smart?.let { stringResource(it.emptyBodyRes()) } ?: stringResource(R.string.empty_playlist_body)
                    StatusMessage(
                        title = emptyTitle,
                        body = emptyBody,
                        icon = Icons.Filled.QueueMusic,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                } else if (state.editable) {
                    ReorderableLazyList(
                        items = state.songs,
                        key = { it.copyId },
                        onMove = onMove,
                        modifier = Modifier.weight(1f),
                    ) { index, song, dragHandle ->
                        PlaylistSongRow(
                            song = song,
                            index = index,
                            lastIndex = state.songs.lastIndex,
                            dragHandle = dragHandle,
                            onPlayAt = { onPlayAt(index) },
                            onPlayNext = { onPlayNext(index) },
                            onAddToQueue = { onAddToQueue(index) },
                            onMoveUp = { onMoveUp(song.position) },
                            onMoveDown = { onMoveDown(song.position) },
                            onRemove = { onRemove(song.position) },
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        itemsIndexed(state.songs, key = { _, song -> song.copyId }, contentType = { _, _ -> "song" }) { index, song ->
                            PlaylistSongRow(
                                song = song,
                                index = index,
                                lastIndex = state.songs.lastIndex,
                                dragHandle = null,
                                onPlayAt = { onPlayAt(index) },
                                onPlayNext = { onPlayNext(index) },
                                onAddToQueue = { onAddToQueue(index) },
                                onMoveUp = { onMoveUp(song.position) },
                                onMoveDown = { onMoveDown(song.position) },
                                onRemove = { onRemove(song.position) },
                            )
                        }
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
    onPlayAt: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
            onClick = onPlayAt,
            modifier = Modifier.weight(1f),
            trailing = {
                LibrarySongMenu(
                    clusterKey = song.clusterKey,
                    copyId = CopyId(song.copyId),
                    source = song.source,
                    onPlayNext = onPlayNext,
                    onAddToQueue = onAddToQueue,
                    extra = { dismiss ->
                        if (dragHandle != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_move_up)) },
                                enabled = index > 0,
                                onClick = {
                                    dismiss()
                                    onMoveUp()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_move_down)) },
                                enabled = index < lastIndex,
                                onClick = {
                                    dismiss()
                                    onMoveDown()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_remove_from_playlist)) },
                                onClick = {
                                    dismiss()
                                    onRemove()
                                },
                            )
                        }
                    },
                )
            },
        )
    }
}

@Composable
private fun PlayActions(
    enabled: Boolean,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
    ) {
        Button(
            onClick = onPlayAll,
            enabled = enabled,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = NavaSpacing.touch),
        ) { Text(stringResource(R.string.action_play_all), maxLines = 1) }
        Button(
            onClick = onShuffle,
            enabled = enabled,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = NavaSpacing.touch),
        ) { Text(stringResource(R.string.action_shuffle), maxLines = 1) }
    }
}

@Composable
private fun DetailMenu(
    onRename: () -> Unit,
    onExport: () -> Unit,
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
                text = { Text(stringResource(R.string.action_delete)) },
                onClick = {
                    open = false
                    onDelete()
                },
            )
        }
    }
}
