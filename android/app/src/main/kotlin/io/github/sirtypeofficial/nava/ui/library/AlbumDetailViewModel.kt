// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.ClusterPlayStat
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.ListSortKeys
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.ui.playback.playVisible
import io.github.sirtypeofficial.nava.ui.playback.readPlaybackLibrary
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class AlbumUiState(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val title: String = "",
    val artistName: String? = null,
    val artistId: String? = null,
    val tracks: List<LibraryRow> = emptyList(),
    val mediaStoreAlbumId: Long? = null,
    val sort: SongSort? = null,
)

class AlbumDetailViewModel(
    private val albumId: AlbumId,
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val settings: SettingsRepository,
    private val playStats: Flow<Map<String, ClusterPlayStat>> = flowOf(emptyMap()),
) : ViewModel() {
    private val _state = MutableStateFlow(AlbumUiState())
    val state: StateFlow<AlbumUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                settings.hideDuplicates,
                settings.listSort(ListSortKeys.album(albumId.value)),
                playStats,
            ) { hide, sort, stats -> Triple(hide, sort, stats) }.collect { (hide, sort, stats) ->
                val details = repository.album(albumId)
                if (details == null) {
                    _state.value = AlbumUiState(loading = false, missing = true, sort = sort)
                    return@collect
                }
                val artistId = details.album.artistName?.let { name ->
                    repository.observeArtists().first().find { it.name == name }?.id?.value
                }
                val visible = if (hide) details.tracks.filter { it.isPreferred } else details.tracks
                val tracks = if (sort == null) visible else sortedSongs(visible, sort, stats = stats)
                _state.value = AlbumUiState(
                    loading = false,
                    title = details.album.title,
                    artistName = details.album.artistName,
                    artistId = artistId,
                    tracks = tracks,
                    mediaStoreAlbumId = details.album.mediaStoreAlbumId,
                    sort = sort,
                )
            }
        }
    }

    fun setSort(sort: SongSort) {
        viewModelScope.launch { settings.setListSort(ListSortKeys.album(albumId.value), sort) }
    }

    fun playFrom(index: Int) = start(index, shuffle = false)

    fun playAll(shuffle: Boolean) = start(0, shuffle)

    private fun start(index: Int, shuffle: Boolean) {
        val tracks = _state.value.tracks
        viewModelScope.launch {
            val loaded = readPlaybackLibrary(settings, repository)
            player.playVisible(
                visible = tracks,
                index = index,
                rule = loaded.rule,
                context = QueueContext.Album(albumId.value),
                library = loaded.songs,
                shuffle = shuffle,
            )
        }
    }

    fun playNextAt(index: Int) {
        val id = _state.value.tracks.getOrNull(index)?.copy?.id ?: return
        viewModelScope.launch(Dispatchers.Main) { player.playNext(id) }
    }

    fun addToQueueAt(index: Int) {
        val id = _state.value.tracks.getOrNull(index)?.copy?.id ?: return
        viewModelScope.launch(Dispatchers.Main) { player.addToQueue(id) }
    }
}
