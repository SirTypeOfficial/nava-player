// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.playback.playVisible
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
)

class AlbumDetailViewModel(
    private val albumId: AlbumId,
    private val repository: LibraryRepository,
    private val player: PlayerController,
    settings: SettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AlbumUiState())
    val state: StateFlow<AlbumUiState> = _state.asStateFlow()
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
            settings.hideDuplicates.collect { hide ->
                val details = repository.album(albumId)
                if (details == null) {
                    _state.value = AlbumUiState(loading = false, missing = true)
                    return@collect
                }
                val artistId = details.album.artistName?.let { name ->
                    repository.observeArtists().first().find { it.name == name }?.id?.value
                }
                val tracks = if (hide) details.tracks.filter { it.isPreferred } else details.tracks
                _state.value = AlbumUiState(
                    loading = false,
                    title = details.album.title,
                    artistName = details.album.artistName,
                    artistId = artistId,
                    tracks = tracks,
                    mediaStoreAlbumId = details.album.mediaStoreAlbumId,
                )
            }
        }
    }

    fun playFrom(index: Int) = start(index, shuffle = false)

    fun playAll(shuffle: Boolean) = start(0, shuffle)

    private fun start(index: Int, shuffle: Boolean) {
        player.playVisible(
            visible = _state.value.tracks,
            index = index,
            rule = nextUp,
            context = QueueContext.Album(albumId.value),
            library = librarySongs,
            shuffle = shuffle,
        )
    }

    fun playNextAt(index: Int) {
        val id = _state.value.tracks.getOrNull(index)?.copy?.id ?: return
        player.playNext(id)
    }

    fun addToQueueAt(index: Int) {
        val id = _state.value.tracks.getOrNull(index)?.copy?.id ?: return
        player.addToQueue(id)
    }
}
