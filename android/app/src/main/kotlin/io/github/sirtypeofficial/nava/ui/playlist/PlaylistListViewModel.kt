// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.PlaylistRepository
import io.github.sirtypeofficial.nava.library.UserPlaylist
import io.github.sirtypeofficial.nava.library.sortingCollator
import io.github.sirtypeofficial.nava.model.PlaylistId
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.ui.library.sortUserPlaylists
import io.github.sirtypeofficial.nava.ui.library.toListSort
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class M3uNotice(
    val matched: Int,
    val skipped: Int,
    val error: Boolean,
)

data class PlaylistListUiState(
    val playlists: List<UserPlaylist> = emptyList(),
    val counts: Map<SmartList, Int> = emptyMap(),
    val nameError: Boolean = false,
    val nameSaved: Boolean = false,
    val notice: M3uNotice? = null,
    val ready: Boolean = false,
)

class PlaylistListViewModel(
    private val playlists: PlaylistRepository,
    private val queries: SmartPlaylistSource,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val playlistSort: Flow<SongSort?> = flowOf(null),
) : ViewModel() {
    private val mutable = MutableStateFlow(PlaylistListUiState())
    val state: StateFlow<PlaylistListUiState> = mutable.asStateFlow()

    init {
        viewModelScope.launch {
            combine(playlists.observeAll(), playlistSort) { rows, sort ->
                if (sort == null) rows else sortUserPlaylists(rows, sort.toListSort(), sortingCollator())
            }.collect { rows ->
                mutable.update { it.copy(playlists = rows, ready = true) }
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val counts = withContext(ioDispatcher) {
                SmartList.entries.associateWith { list -> smartPageCount(queries.rows(list)) }
            }
            mutable.update { it.copy(counts = counts) }
        }
    }

    fun beginNaming() {
        mutable.update { it.copy(nameError = false, nameSaved = false) }
    }

    fun consumeNameSaved() {
        mutable.update { it.copy(nameSaved = false) }
    }

    fun consumeNotice() {
        mutable.update { it.copy(notice = null) }
    }

    fun create(name: String) {
        viewModelScope.launch {
            try {
                withContext(ioDispatcher) { playlists.create(name) }
                mutable.update { it.copy(nameError = false, nameSaved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                mutable.update { it.copy(nameError = true, nameSaved = false) }
            }
        }
    }

    fun rename(id: String, name: String) {
        viewModelScope.launch {
            try {
                withContext(ioDispatcher) { playlists.rename(PlaylistId(id), name) }
                mutable.update { it.copy(nameError = false, nameSaved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                mutable.update { it.copy(nameError = true, nameSaved = false) }
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            withContext(ioDispatcher) { playlists.delete(PlaylistId(id)) }
        }
    }

    fun import(name: String, text: String) {
        viewModelScope.launch {
            try {
                val result = withContext(ioDispatcher) { playlists.importM3u(name, text) }
                mutable.update {
                    it.copy(notice = M3uNotice(result.matched.size, result.skipped, result.isError))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                mutable.update { it.copy(nameError = true) }
            }
        }
    }

    suspend fun export(id: String): String = withContext(ioDispatcher) {
        playlists.exportM3u(PlaylistId(id))
    }
}
