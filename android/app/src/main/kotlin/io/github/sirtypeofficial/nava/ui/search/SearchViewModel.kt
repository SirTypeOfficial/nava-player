// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.playback.playVisible
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val hasResult: Boolean = false,
    val songs: List<LibraryRow> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
)

@OptIn(FlowPreview::class)
class SearchViewModel(
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val settings: SettingsRepository,
) : ViewModel() {
    private val queries = MutableStateFlow("")
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()
    private var nextUp = NextUpRule.SameContext
    private var librarySongs = emptyList<LibraryRow>()

    init {
        viewModelScope.launch {
            settings.nextUpRule.collect { nextUp = NextUpRule.fromKey(it) }
        }
        viewModelScope.launch {
            combine(repository.observeSongs(), settings.songSort) { songs, sort ->
                sortedSongs(songs, sort)
            }.collect { librarySongs = it }
        }
        viewModelScope.launch {
            queries.debounce(200).collectLatest { text ->
                if (text.isBlank()) {
                    _state.update {
                        it.copy(
                            loading = false,
                            hasResult = false,
                            songs = emptyList(),
                            albums = emptyList(),
                            artists = emptyList(),
                        )
                    }
                    return@collectLatest
                }
                settings.rememberSearch(text)
                val found = repository.search(text, settings.hideDuplicates.first())
                _state.update {
                    it.copy(
                        loading = false,
                        hasResult = true,
                        songs = found.songs,
                        albums = found.albums,
                        artists = found.artists,
                    )
                }
            }
        }
    }

    fun onQueryChange(value: String) {
        queries.value = value
        _state.update { current ->
            if (value.isBlank()) {
                current.copy(
                    query = value,
                    loading = false,
                    hasResult = false,
                    songs = emptyList(),
                    albums = emptyList(),
                    artists = emptyList(),
                )
            } else {
                current.copy(query = value, loading = true)
            }
        }
    }

    fun clear() = onQueryChange("")

    fun playAt(index: Int) {
        player.playVisible(
            visible = _state.value.songs,
            index = index,
            rule = nextUp,
            context = QueueContext.SearchResults(_state.value.query),
            library = librarySongs,
        )
    }

    fun playNextAt(index: Int) {
        val id = _state.value.songs.getOrNull(index)?.copy?.id ?: return
        player.playNext(id)
    }

    fun addToQueueAt(index: Int) {
        val id = _state.value.songs.getOrNull(index)?.copy?.id ?: return
        player.addToQueue(id)
    }
}
