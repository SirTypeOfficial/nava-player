// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.library.FavoritesRepository
import io.github.sirtypeofficial.nava.library.PlaylistRepository
import io.github.sirtypeofficial.nava.library.UserPlaylist
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.PlaylistId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface SongNotice {
    data class Added(val count: Int) : SongNotice
}

data class SongActionsUiState(
    val favoriteKeys: Set<String> = emptySet(),
    val playlists: List<UserPlaylist> = emptyList(),
    val pendingCopyId: String? = null,
    val creating: Boolean = false,
    val nameError: Boolean = false,
    val notice: SongNotice? = null,
)

class SongActionsViewModel(
    private val favorites: FavoritesRepository,
    private val playlists: PlaylistRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val mutable = MutableStateFlow(SongActionsUiState())
    val state: StateFlow<SongActionsUiState> = mutable.asStateFlow()

    init {
        viewModelScope.launch {
            favorites.observe().collect { keys ->
                mutable.update { it.copy(favoriteKeys = keys) }
            }
        }
        viewModelScope.launch {
            playlists.observeAll().collect { rows ->
                mutable.update { it.copy(playlists = rows) }
            }
        }
    }

    fun toggle(clusterKey: String, source: FavoriteSource) {
        viewModelScope.launch {
            withContext(ioDispatcher) { favorites.toggle(clusterKey, source) }
        }
    }

    fun open(copyId: CopyId) {
        mutable.update { it.copy(pendingCopyId = copyId.value, creating = false, nameError = false) }
    }

    fun dismiss() {
        mutable.update { it.copy(pendingCopyId = null, creating = false, nameError = false) }
    }

    fun beginCreate() {
        mutable.update { it.copy(creating = true, nameError = false) }
    }

    fun dismissCreate() {
        mutable.update { it.copy(creating = false, nameError = false) }
    }

    fun consumeNotice() {
        mutable.update { it.copy(notice = null) }
    }

    fun add(playlistId: String) {
        val copyId = mutable.value.pendingCopyId ?: return
        viewModelScope.launch {
            val count = withContext(ioDispatcher) {
                playlists.addCopies(PlaylistId(playlistId), listOf(CopyId(copyId)))
            }
            mutable.update { it.copy(pendingCopyId = null, creating = false, notice = SongNotice.Added(count)) }
        }
    }

    fun createAndAdd(name: String) {
        val copyId = mutable.value.pendingCopyId ?: return
        viewModelScope.launch {
            try {
                val count = withContext(ioDispatcher) {
                    val id = playlists.create(name)
                    playlists.addCopies(id, listOf(CopyId(copyId)))
                }
                mutable.update {
                    it.copy(pendingCopyId = null, creating = false, nameError = false, notice = SongNotice.Added(count))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                mutable.update { it.copy(nameError = true) }
            }
        }
    }
}

class SongActionsController(
    private val viewModel: SongActionsViewModel,
    private val favoriteKeys: Set<String>,
) {
    fun isFavorite(clusterKey: String): Boolean = clusterKey in favoriteKeys

    fun toggle(clusterKey: String, source: FavoriteSource) = viewModel.toggle(clusterKey, source)

    fun open(copyId: CopyId) = viewModel.open(copyId)
}

val LocalSongActions = staticCompositionLocalOf<SongActionsController?> { null }
