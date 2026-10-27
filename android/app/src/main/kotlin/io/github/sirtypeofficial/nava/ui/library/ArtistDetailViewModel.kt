// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.ArtistId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ArtistUiState(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val name: String = "",
    val albums: List<Album> = emptyList(),
    val tracks: List<LibraryRow> = emptyList(),
)

class ArtistDetailViewModel(
    private val artistId: ArtistId,
    private val repository: LibraryRepository,
    private val player: PlayerController,
) : ViewModel() {
    private val _state = MutableStateFlow(ArtistUiState())
    val state: StateFlow<ArtistUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val details = repository.artist(artistId)
            if (details == null) {
                _state.value = ArtistUiState(loading = false, missing = true)
                return@launch
            }
            _state.value = ArtistUiState(
                loading = false,
                name = details.artist.name,
                albums = details.albums,
                tracks = details.tracks.sortedWith(compareBy({ it.copy.album.orEmpty() }, { it.copy.title })),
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
                contextLabel = _state.value.name,
                shuffle = false,
            ),
        )
    }
}
