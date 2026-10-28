// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.cachedIn
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.library.LibraryQuery
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.components.DetailTopBar
import io.github.sirtypeofficial.nava.ui.components.SkeletonLines
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.playback.playVisible
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

@Composable
fun FolderListRoute(
    onBack: () -> Unit,
    onFolder: (String) -> Unit,
) {
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel { FolderListViewModel(koin.get()) }
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(title = stringResource(R.string.search_browse_folders), showTitle = true, onBack = onBack)
        if (folders.isEmpty()) {
            Text(
                text = stringResource(R.string.search_folders_empty),
                modifier = Modifier.padding(NavaSpacing.lg),
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(folders, key = { it }, contentType = { "folder" }) { folder ->
                    TrackRow(
                        title = isolate(folder),
                        artist = "",
                        durationMs = null,
                        onClick = { onFolder(folder) },
                    )
                }
            }
        }
    }
}

@Composable
fun FolderSongsRoute(
    folder: String,
    onBack: () -> Unit,
) {
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel(key = folder) {
        FolderSongsViewModel(
            folder = folder,
            repository = koin.get(),
            player = koin.get(),
            settings = koin.get(),
        )
    }
    val songs = viewModel.songs.collectAsLazyPagingItems()
    val unknownTitle = stringResource(R.string.unknown_title)
    val unknownArtist = stringResource(R.string.unknown_artist)
    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(title = isolate(folder), showTitle = true, onBack = onBack)
        when {
            songs.loadState.refresh is LoadState.Loading && songs.itemCount == 0 ->
                SkeletonLines(modifier = Modifier.fillMaxSize())
            songs.itemCount == 0 && songs.loadState.refresh is LoadState.NotLoading ->
                Text(
                    text = stringResource(R.string.search_folder_empty),
                    modifier = Modifier.padding(NavaSpacing.lg),
                    style = MaterialTheme.typography.bodyLarge,
                )
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(
                    count = songs.itemCount,
                    key = { index -> songs.peek(index)?.copy?.id?.value ?: "folder-song-$index" },
                    contentType = { "song" },
                ) { index ->
                    val row = songs[index] ?: return@items
                    TrackRow(
                        title = row.copy.title.ifBlank { unknownTitle },
                        artist = row.copy.artists.joinToString().ifBlank { unknownArtist },
                        durationMs = row.copy.durationMs,
                        albumId = row.mediaStoreAlbumId,
                        mediaStoreId = row.mediaStoreId,
                        onClick = { viewModel.play(row.copy.id.value) },
                    )
                }
            }
        }
    }
}

private class FolderListViewModel(
    repository: LibraryRepository,
) : ViewModel() {
    val folders = repository.observeFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

private class FolderSongsViewModel(
    private val folder: String,
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val settings: SettingsRepository,
) : ViewModel() {
    val songs = repository.pagedSongs(LibraryQuery(folderPrefix = folder)).cachedIn(viewModelScope)
    private var nextUp = NextUpRule.SameContext

    init {
        viewModelScope.launch {
            settings.nextUpRule.collect { nextUp = NextUpRule.fromKey(it) }
        }
    }

    fun play(copyId: String) {
        viewModelScope.launch {
            val rows = repository.songs(LibraryQuery(folderPrefix = folder), null, Int.MAX_VALUE).items
            val index = rows.indexOfFirst { it.copy.id.value == copyId }
            if (index < 0) return@launch
            player.playVisible(
                visible = rows,
                index = index,
                rule = nextUp,
                context = QueueContext.Folder(folder),
                library = rows,
            )
        }
    }
}
