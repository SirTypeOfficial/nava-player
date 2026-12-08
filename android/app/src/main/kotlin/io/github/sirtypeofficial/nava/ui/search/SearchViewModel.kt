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
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.ui.playback.playVisible
import io.github.sirtypeofficial.nava.ui.playback.readPlaybackLibrary
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Live results wait this long after the last keystroke. Enter does not wait. */
internal const val SEARCH_DEBOUNCE_MS: Long = 200

data class PickedSong(val copyId: String, val title: String, val artist: String)

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val hasResult: Boolean = false,
    val songCount: Int = 0,
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val recent: List<String> = emptyList(),
    val picks: List<PickedSong> = emptyList(),
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val settings: SettingsRepository,
    computeContext: CoroutineContext = EmptyCoroutineContext,
    private val resultTiming: (Long) -> Unit = {},
) : ViewModel() {
    private val queries = MutableStateFlow("")
    private val submitted = MutableSharedFlow<String>(extraBufferCapacity = 1)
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
    private var pickRows = emptyList<LibraryRow>()
    private var ruleSeen = false
    private var librarySeen = false

    init {
        viewModelScope.launch {
            withContext(computeContext) { repository.prepareSearch() }
        }
        viewModelScope.launch { settings.migrateSearchHistory() }
        viewModelScope.launch {
            settings.searchHistory.collect { history ->
                _state.update { it.copy(recent = history) }
            }
        }
        viewModelScope.launch {
            settings.nextUpRule.collect {
                nextUp = NextUpRule.fromKey(it)
                ruleSeen = true
            }
        }
        viewModelScope.launch {
            combine(repository.observeSongs(), settings.songSort, settings.hideDuplicates) { songs, sort, hide ->
                sortedSongs(if (hide) songs.filter { it.isPreferred } else songs, sort)
            }.flowOn(computeContext).collect { rows ->
                librarySongs = rows
                librarySeen = true
            }
        }
        viewModelScope.launch {
            combine(settings.searchPicks, repository.observeSongs()) { ids, rows ->
                val byId = rows.associateBy { it.copy.id.value }
                ids.mapNotNull { byId[it] }
            }.collect { rows ->
                pickRows = rows
                _state.update { state ->
                    state.copy(picks = rows.map { PickedSong(it.copy.id.value, it.copy.title, it.copy.artists.joinToString(", ")) })
                }
            }
        }
        viewModelScope.launch {
            merge(queries.debounce(SEARCH_DEBOUNCE_MS), submitted).collectLatest { text ->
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
                val startedNs = System.nanoTime()
                val found = withContext(computeContext) {
                    repository.search(text, settings.hideDuplicates.first())
                }
                resultTiming((System.nanoTime() - startedNs) / 1_000_000L)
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
        val text = queries.value
        viewModelScope.launch {
            settings.rememberSearch(text)
            submitted.emit(text)
        }
    }

    fun removeRecent(query: String) {
        viewModelScope.launch { settings.removeSearch(query) }
    }

    fun clearRecent() {
        viewModelScope.launch { settings.clearSearchHistory() }
    }

    fun playAt(index: Int) {
        rankedSongs.value.getOrNull(index)?.let { row ->
            viewModelScope.launch { settings.rememberSearchPick(row.copy.id.value) }
        }
        playWithRule(rankedSongs.value, index, QueueContext.SearchResults(_state.value.query))
    }

    fun playNextAt(index: Int) {
        val id = rankedSongs.value.getOrNull(index)?.copy?.id ?: return
        viewModelScope.launch(Dispatchers.Main) { player.playNext(id) }
    }

    fun addToQueueAt(index: Int) {
        val id = rankedSongs.value.getOrNull(index)?.copy?.id ?: return
        viewModelScope.launch(Dispatchers.Main) { player.addToQueue(id) }
    }

    fun playPick(index: Int) {
        val rows = pickRows
        if (index !in rows.indices) return
        viewModelScope.launch { settings.rememberSearchPick(rows[index].copy.id.value) }
        playWithRule(rows, index, QueueContext.SearchResults(""))
    }

    /**
     * StateFlow settings (tests, and any hot cache) are read here, so a tap uses the saved rule.
     * DataStore is not a StateFlow: after the first emission the collector's value is current;
     * a tap before that emission waits for the stored rule and the whole library.
     */
    private fun playWithRule(visible: List<LibraryRow>, index: Int, context: QueueContext) {
        val liveRule = (settings.nextUpRule as? StateFlow<String>)?.let { NextUpRule.fromKey(it.value) }
        val liveLibrary = liveLibrary()
        if (liveRule != null && liveLibrary != null) {
            player.playVisible(visible, index, liveRule, context, liveLibrary)
            return
        }
        if (ruleSeen && librarySeen) {
            player.playVisible(visible, index, nextUp, context, librarySongs)
            return
        }
        viewModelScope.launch {
            val loaded = readPlaybackLibrary(settings, repository)
            player.playVisible(visible, index, loaded.rule, context, loaded.songs)
        }
    }

    private fun liveLibrary(): List<LibraryRow>? {
        val songs = repository.observeSongs() as? StateFlow<List<LibraryRow>> ?: return null
        val hideFlow = settings.hideDuplicates as? StateFlow<Boolean> ?: return null
        val sortFlow = settings.songSort as? StateFlow<SongSort> ?: return null
        val all = songs.value.let { rows -> if (hideFlow.value) rows.filter { it.isPreferred } else rows }
        return sortedSongs(all, sortFlow.value)
    }

    fun removePick(copyId: String) {
        viewModelScope.launch { settings.removeSearchPick(copyId) }
    }

    fun clearPicks() {
        viewModelScope.launch { settings.clearSearchPicks() }
    }
}
