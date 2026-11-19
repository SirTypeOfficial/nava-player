// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.cachedIn
import io.github.sirtypeofficial.nava.library.LibraryPaging
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.libraryListPagingSource
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.playback.playVisible
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val hasResult: Boolean = false,
    val songCount: Int = 0,
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val recent: List<String> = emptyList(),
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val settings: SettingsRepository,
    computeContext: CoroutineContext = EmptyCoroutineContext,
) : ViewModel() {
    private val queries = MutableStateFlow("")
    private val rankedSongs = MutableStateFlow<List<LibraryRow>>(emptyList())
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()
    val songs: Flow<PagingData<LibraryRow>> = rankedSongs.flatMapLatest { rows ->
        Pager(
            config = LibraryPaging.config,
            pagingSourceFactory = { libraryListPagingSource(rows) },
        ).flow
    }.cachedIn(viewModelScope)
    private var nextUp = NextUpRule.SameContext
    private var librarySongs = emptyList<LibraryRow>()

    init {
        viewModelScope.launch { settings.migrateSearchHistory() }
        viewModelScope.launch {
            settings.searchHistory.collect { history ->
                _state.update { it.copy(recent = history) }
            }
        }
        viewModelScope.launch {
            settings.nextUpRule.collect { nextUp = NextUpRule.fromKey(it) }
        }
        viewModelScope.launch {
            combine(repository.observeSongs(), settings.songSort) { songs, sort ->
                sortedSongs(songs, sort)
            }.flowOn(computeContext).collect { librarySongs = it }
        }
        viewModelScope.launch {
            queries.debounce(200).collectLatest { text ->
                if (text.isBlank()) {
                    rankedSongs.value = emptyList()
                    _state.update {
                        it.copy(
                            loading = false,
                            hasResult = false,
                            songCount = 0,
                            albums = emptyList(),
                            artists = emptyList(),
                        )
                    }
                    return@collectLatest
                }
                val found = repository.search(text, settings.hideDuplicates.first())
                rankedSongs.value = found.songs
                _state.update {
                    it.copy(
                        loading = false,
                        hasResult = true,
                        songCount = found.songs.size,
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
                rankedSongs.value = emptyList()
                current.copy(
                    query = value,
                    loading = false,
                    hasResult = false,
                    songCount = 0,
                    albums = emptyList(),
                    artists = emptyList(),
                )
            } else {
                current.copy(query = value, loading = true)
            }
        }
    }

    fun clear() = onQueryChange("")

    fun submitQuery() {
        viewModelScope.launch { settings.rememberSearch(queries.value) }
    }

    fun removeRecent(query: String) {
        viewModelScope.launch { settings.removeSearch(query) }
    }

    fun clearRecent() {
        viewModelScope.launch { settings.clearSearchHistory() }
    }

    fun playAt(index: Int) {
        submitQuery()
        player.playVisible(
            visible = rankedSongs.value,
            index = index,
            rule = nextUp,
            context = QueueContext.SearchResults(_state.value.query),
            library = librarySongs,
        )
    }

    fun playNextAt(index: Int) {
        val id = rankedSongs.value.getOrNull(index)?.copy?.id ?: return
        player.playNext(id)
    }

    fun addToQueueAt(index: Int) {
        val id = rankedSongs.value.getOrNull(index)?.copy?.id ?: return
        player.addToQueue(id)
    }
}
