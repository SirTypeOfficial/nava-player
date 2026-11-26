// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.ClusterPlayStat
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.ListSortKeys
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.ArtistId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.ui.playback.playVisible
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class ArtistUiState(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val name: String = "",
    val albums: List<Album> = emptyList(),
    val tracks: List<LibraryRow> = emptyList(),
    val sort: SongSort? = null,
)

class ArtistDetailViewModel(
    private val artistId: ArtistId,
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val settings: SettingsRepository,
    private val playStats: Flow<Map<String, ClusterPlayStat>> = flowOf(emptyMap()),
) : ViewModel() {
    private val _state = MutableStateFlow(ArtistUiState())
    val state: StateFlow<ArtistUiState> = _state.asStateFlow()
    private var nextUp = NextUpRule.SameContext
    private var librarySongs = emptyList<LibraryRow>()

    init {
        viewModelScope.launch {
            settings.nextUpRule.collect { nextUp = NextUpRule.fromKey(it) }
        }
        viewModelScope.launch {
            combine(repository.observeSongs(), settings.songSort, settings.hideDuplicates) { songs, sort, hide ->
                sortedSongs(if (hide) songs.filter { it.isPreferred } else songs, sort)
            }.collect { librarySongs = it }
        }
        viewModelScope.launch {
            combine(
                settings.hideDuplicates,
                settings.listSort(ListSortKeys.artist(artistId.value)),
                playStats,
            ) { hide, sort, stats -> Triple(hide, sort, stats) }.collect { (hide, sort, stats) ->
                val details = repository.artist(artistId)
                if (details == null) {
                    _state.value = ArtistUiState(loading = false, missing = true, sort = sort)
                    return@collect
                }
                val visible = if (hide) details.tracks.filter { it.isPreferred } else details.tracks
                val tracks = if (sort == null) {
                    visible.sortedWith(compareBy({ it.copy.album.orEmpty() }, { it.copy.title }))
                } else {
                    sortedSongs(visible, sort, stats = stats)
                }
                _state.value = ArtistUiState(
                    loading = false,
                    name = details.artist.name,
                    albums = details.albums,
                    tracks = tracks,
                    sort = sort,
                )
            }
        }
    }

    fun setSort(sort: SongSort) {
        viewModelScope.launch { settings.setListSort(ListSortKeys.artist(artistId.value), sort) }
    }

    fun playFrom(index: Int) = start(index, shuffle = false)

    fun playAll(shuffle: Boolean) = start(0, shuffle)

    private fun start(index: Int, shuffle: Boolean) {
        player.playVisible(
            visible = _state.value.tracks,
            index = index,
            rule = nextUp,
            context = QueueContext.Artist(artistId.value),
            library = librarySongs,
            shuffle = shuffle,
        )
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
