// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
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
)

class AlbumDetailViewModel(
    private val albumId: AlbumId,
    private val repository: LibraryRepository,
    private val player: PlayerController,
) : ViewModel() {
    private val _state = MutableStateFlow(AlbumUiState())
    val state: StateFlow<AlbumUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val details = repository.album(albumId)
            if (details == null) {
                _state.value = AlbumUiState(loading = false, missing = true)
                return@launch
            }
            val artistId = details.album.artistName?.let { name ->
                repository.observeArtists().first().find { it.name == name }?.id?.value
            }
            _state.value = AlbumUiState(
                loading = false,
                title = details.album.title,
                artistName = details.album.artistName,
                artistId = artistId,
                tracks = details.tracks,
                mediaStoreAlbumId = details.album.mediaStoreAlbumId,
            )
        }
    }

    fun playFrom(index: Int) {
        val tracks = _state.value.tracks
        if (index !in tracks.indices) return
        player.play(
            PlayRequest(
                copyIds = tracks.map { it.copy.id },
                startIndex = index,
                contextLabel = _state.value.title,
                shuffle = false,
            ),
        )
    }
}
