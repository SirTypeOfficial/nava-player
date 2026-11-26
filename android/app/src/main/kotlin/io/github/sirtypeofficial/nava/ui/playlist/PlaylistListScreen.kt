// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.library.ListSortKeys
import io.github.sirtypeofficial.nava.library.UserPlaylist
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.components.ListPage
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.navaItemPlacement
import io.github.sirtypeofficial.nava.ui.format.isolate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

@Composable
fun PlaylistsPane(
    onOpenUser: (String) -> Unit,
    onOpenSmart: (SmartList) -> Unit,
    report: (String) -> Unit,
    onBack: () -> Unit,
    notice: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val context = LocalContext.current
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel {
        PlaylistListViewModel(
            playlists = koin.get(),
            queries = RoomSmartPlaylistSource(koin.get()),
            ioDispatcher = koin.get<NavaDispatchers>().io,
            playlistSort = koin.get<SettingsRepository>().listSort(ListSortKeys.PLAYLISTS),
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val imported = stringResource(R.string.snackbar_import_result)
    val none = stringResource(R.string.snackbar_import_none)
    val readFailed = stringResource(R.string.snackbar_file_failed)
    val exportWritten = stringResource(R.string.snackbar_export_written)
    val exportFailed = stringResource(R.string.snackbar_export_failed)
    val fallbackName = stringResource(R.string.playlist_imported_name)
    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        report(if (notice.error) none else imported.format(notice.matched, notice.skipped))
        viewModel.consumeNotice()
    }
    val scope = rememberCoroutineScope()
    var pendingExport by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        val text = pendingExport
        pendingExport = null
        if (uri == null || text == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val ok = PlaylistFiles.write(context.contentResolver, uri, text)
            withContext(Dispatchers.Main) { report(if (ok) exportWritten else exportFailed) }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val name = PlaylistFiles.displayName(context.contentResolver, uri, fallbackName)
            val text = PlaylistFiles.read(context.contentResolver, uri)
            withContext(Dispatchers.Main) {
                if (text == null) report(readFailed) else viewModel.import(name, text)
            }
        }
    }
    var naming by remember { mutableStateOf<Naming?>(null) }
    var deleting by remember { mutableStateOf<UserPlaylist?>(null) }
    LaunchedEffect(state.nameSaved) {
        if (state.nameSaved) {
            naming = null
            viewModel.consumeNameSaved()
        }
    }
    PlaylistListBody(
        state = state,
        onBack = onBack,
        notice = notice,
        actions = actions,
        onOpenUser = onOpenUser,
        onOpenSmart = onOpenSmart,
        onCreate = {
            viewModel.beginNaming()
            naming = Naming.Create
        },
        onImport = { importLauncher.launch(arrayOf("*/*")) },
        onRename = {
            viewModel.beginNaming()
            naming = Naming.Rename(it)
        },
        onDelete = { deleting = it },
        onExport = { playlist ->
            scope.launch {
                pendingExport = viewModel.export(playlist.id.value)
                exportLauncher.launch("${playlist.name}.m3u")
            }
        },
    )
    val pending = naming
    if (pending != null) {
        PlaylistNameDialog(
            title = stringResource(if (pending is Naming.Create) R.string.action_new_playlist else R.string.action_rename),
            confirmLabel = stringResource(if (pending is Naming.Create) R.string.action_create else R.string.action_rename),
            initial = (pending as? Naming.Rename)?.playlist?.name.orEmpty(),
            error = state.nameError,
            onDismiss = { naming = null },
            onConfirm = { name ->
                when (pending) {
                    Naming.Create -> viewModel.create(name)
                    is Naming.Rename -> viewModel.rename(pending.playlist.id.value, name)
                }
            },
        )
    }
    if (deleting != null) {
        ConfirmDeleteDialog(
            onDismiss = { deleting = null },
            onConfirm = {
                deleting?.let { viewModel.delete(it.id.value) }
                deleting = null
            },
        )
    }
}

private sealed interface Naming {
    data object Create : Naming
    data class Rename(val playlist: UserPlaylist) : Naming
}

@Composable
private fun PlaylistListBody(
    state: PlaylistListUiState,
    onBack: () -> Unit,
    notice: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenSmart: (SmartList) -> Unit,
    onCreate: () -> Unit,
    onImport: () -> Unit,
    onRename: (UserPlaylist) -> Unit,
    onDelete: (UserPlaylist) -> Unit,
    onExport: (UserPlaylist) -> Unit,
) {
    val builtin = stringResource(R.string.playlist_section_builtin)
    val yours = stringResource(R.string.playlist_section_yours)
    val smartNames = listOf(
        smartTitle(SmartList.Favorites),
        smartTitle(SmartList.RecentlyPlayed),
        smartTitle(SmartList.MostPlayed),
        smartTitle(SmartList.RecentlyPicked),
        smartTitle(SmartList.RecentlyAdded),
        smartTitle(SmartList.NeverPlayed),
    )
    val labels = buildList {
        add("")
        add(builtin)
        addAll(smartNames)
        add(yours)
        when {
            !state.ready -> add("")
            state.playlists.isEmpty() -> add("")
            else -> state.playlists.forEach { add(it.name) }
        }
    }
    ListPage(
        title = stringResource(R.string.library_tab_playlists),
        onBack = onBack,
        labels = labels,
        belowBar = notice,
        actions = actions,
    ) {
        item(key = "actions", contentType = "actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NavaSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(NavaSpacing.sm),
            ) {
                TextButton(
                    onClick = onCreate,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = NavaSpacing.touch),
                ) { Text(stringResource(R.string.action_new_playlist), maxLines = 1) }
                TextButton(
                    onClick = onImport,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = NavaSpacing.touch),
                ) { Text(stringResource(R.string.action_import_m3u), maxLines = 1) }
            }
        }
        item(key = "builtin-label", contentType = "label") { SectionLabel(R.string.playlist_section_builtin) }
        items(SmartList.entries, key = { it.route }, contentType = { "smart" }) { list ->
            val count = state.counts[list] ?: 0
            TrackRow(
                modifier = navaItemPlacement(),
                title = smartTitle(list),
                artist = pluralStringResource(R.plurals.song_count, count, count),
                durationMs = null,
                onClick = { onOpenSmart(list) },
            )
        }
        item(key = "yours-label", contentType = "label") { SectionLabel(R.string.playlist_section_yours) }
        if (!state.ready) {
            item(key = "loading-yours", contentType = "loading") {
                StatusMessage(
                    title = stringResource(R.string.state_loading_title),
                    body = stringResource(R.string.state_loading_body),
                    icon = Icons.Filled.PlaylistAdd,
                    modifier = Modifier.fillMaxWidth(),
                    loading = true,
                )
            }
        } else if (state.playlists.isEmpty()) {
            item(key = "empty-yours", contentType = "empty") {
                StatusMessage(
                    title = stringResource(R.string.empty_playlists_title),
                    body = stringResource(R.string.empty_playlists_body),
                    icon = Icons.Filled.PlaylistAdd,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        items(state.playlists, key = { it.id.value }, contentType = { "playlist" }) { playlist ->
            TrackRow(
                modifier = navaItemPlacement(),
                title = isolate(playlist.name),
                artist = pluralStringResource(R.plurals.song_count, playlist.entryCount, playlist.entryCount),
                durationMs = null,
                onClick = { onOpenUser(playlist.id.value) },
                trailing = {
                    PlaylistRowMenu(
                        onRename = { onRename(playlist) },
                        onExport = { onExport(playlist) },
                        onDelete = { onDelete(playlist) },
                    )
                },
            )
        }
    }
}

@Composable
private fun SectionLabel(label: Int) {
    Text(
        text = stringResource(label),
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
    )
}

@Composable
private fun PlaylistRowMenu(
    onRename: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(NavaSpacing.touch)) {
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
