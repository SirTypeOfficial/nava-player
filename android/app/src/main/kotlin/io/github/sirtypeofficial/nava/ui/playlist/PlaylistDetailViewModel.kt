// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.library.LibraryPaging
import io.github.sirtypeofficial.nava.library.PlaylistRepository
import io.github.sirtypeofficial.nava.library.PlaylistTrack
import io.github.sirtypeofficial.nava.library.SmartPlaylistRow
import io.github.sirtypeofficial.nava.library.SortableTrack
import io.github.sirtypeofficial.nava.library.libraryListPagingSource
import io.github.sirtypeofficial.nava.library.sortingCollator
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.PlaylistId
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.ui.components.reorderTarget
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.ui.library.indexOfOrderedCopy
import io.github.sirtypeofficial.nava.ui.library.orderByTracks
import io.github.sirtypeofficial.nava.ui.library.toListSort
import io.github.sirtypeofficial.nava.ui.library.toSortable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class PlaylistSongUi(
    val position: Int,
    val copyId: String,
    val clusterKey: String,
    val title: String,
    val durationMs: Long?,
    val source: FavoriteSource,
    val mediaStoreAlbumId: Long? = null,
    val mediaStoreId: Long? = null,
)

data class PlaylistDetailUiState(
    val smart: SmartList? = null,
    val title: String = "",
    val editSongs: List<PlaylistSongUi> = emptyList(),
    val editing: Boolean = false,
    val editable: Boolean = false,
    val missing: Boolean = false,
    val loading: Boolean = true,
    val deleted: Boolean = false,
    val nameError: Boolean = false,
    val nameSaved: Boolean = false,
)

class PlaylistDetailViewModel(
    private val playlistId: String?,
    private val smart: SmartList?,
    private val playlists: PlaylistRepository,
    private val queries: SmartPlaylistSource,
    private val player: PlayerController,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val hiddenCopyIds: suspend () -> Set<String> = { emptySet() },
    private val statsChanges: Flow<Any?> = emptyFlow(),
    private val trackSort: Flow<SongSort?> = flowOf(null),
    private val songFacts: Flow<Map<String, SortableTrack>> = flowOf(emptyMap()),
) : ViewModel() {
    private val mutable = MutableStateFlow(PlaylistDetailUiState(smart = smart))
    val state: StateFlow<PlaylistDetailUiState> = mutable.asStateFlow()
    private val smartRefresh = MutableStateFlow(0)
    private var pendingMoves = 0
    private val moveLock = Mutex()

    val tracks: Flow<PagingData<PlaylistSongUi>> = run {
        val list = smart
        val id = playlistId
        when {
            list != null -> combine(smartRefresh, trackSort, songFacts) { _, sort, facts ->
                sort to facts
            }.flatMapLatest { (sort, facts) ->
                flow {
                    val rows = withContext(ioDispatcher) { queries.rows(list) }
                    mutable.update { it.copy(loading = false, editable = false, missing = false) }
                    val ordered = if (sort == null) {
                        rows.mapIndexed { index, row -> row.toUi(index) }
                    } else {
                        orderByTracks(rows, sort.toListSort(), sortingCollator()) { row ->
                            row.toSortable(facts[row.copyId])
                        }.mapIndexed { index, row -> row.toUi(index) }
                    }
                    emit(ordered)
                }.flatMapLatest { rows ->
                    Pager(LibraryPaging.config) { libraryListPagingSource(rows) }.flow
                }
            }
            !id.isNullOrBlank() -> trackSort.flatMapLatest { sort ->
                if (sort == null) {
                    playlists.pagedTracks(PlaylistId(id)).map { page ->
                        page.map { track: PlaylistTrack -> track.toUi() }
                    }
                } else {
                    combine(playlists.observe(PlaylistId(id)), songFacts) { detail, facts ->
                        val entries = detail?.entries.orEmpty()
                        orderByTracks(entries, sort.toListSort(), sortingCollator()) { track ->
                            track.toSortable(facts[track.copyId.value])
                        }.map { it.toUi() }
                    }.flatMapLatest { rows ->
                        Pager(LibraryPaging.config) { libraryListPagingSource(rows) }.flow
                    }
                }
            }
            else -> flowOf(PagingData.empty())
        }
    }.cachedIn(viewModelScope)

    init {
        val raw = playlistId
        when {
            smart != null -> {
                viewModelScope.launch {
                    statsChanges.drop(1).collect { smartRefresh.update { it + 1 } }
                }
            }
            !raw.isNullOrBlank() -> {
                val id = raw
                viewModelScope.launch {
                    playlists.observeMeta(PlaylistId(id)).collect { meta ->
                        if (meta == null) {
                            pendingMoves = 0
                            mutable.update { current ->
                                current.copy(
                                    missing = true,
                                    loading = false,
                                    editable = false,
                                    editing = false,
                                    editSongs = emptyList(),
                                )
                            }
                        } else {
                            mutable.update { current ->
                                current.copy(title = meta.name, editable = true, missing = false, loading = false)
                            }
                        }
                    }
                }
            }
            else -> mutable.update { it.copy(missing = true, loading = false) }
        }
    }

    fun reload() {
        if (smart == null) return
        smartRefresh.update { it + 1 }
    }

    fun beginNaming() {
        mutable.update { it.copy(nameError = false, nameSaved = false) }
    }

    fun consumeNameSaved() {
        mutable.update { it.copy(nameSaved = false) }
    }

    fun beginEdit() {
        val id = playlistId ?: return
        viewModelScope.launch {
            val rows = withContext(ioDispatcher) { playlists.tracks(PlaylistId(id)) }
            mutable.update { it.copy(editing = true, editSongs = rows.map { row -> row.toUi() }) }
        }
    }

    fun endEdit() {
        pendingMoves = 0
        mutable.update { it.copy(editing = false, editSongs = emptyList()) }
    }

    fun playAt(index: Int) {
        viewModelScope.launch {
            val listed = listedIds()
            val tapped = listed.getOrNull(index) ?: return@launch
            val ids = playable(listed)
            val start = ids.indexOfFirst { it == tapped }
            if (start < 0) return@launch
            playIds(ids, start, shuffle = false)
        }
    }

    suspend fun indexOfCopy(copyId: String): Int? = indexOfOrderedCopy(listedIds().map { it.value }, copyId)

    fun playCopy(copyId: String) {
        viewModelScope.launch {
            val ids = playable(currentIds())
            val index = ids.indexOfFirst { it.value == copyId }
            if (index < 0) return@launch
            playIds(ids, index, shuffle = false)
        }
    }

    fun playAll(shuffle: Boolean) {
        viewModelScope.launch {
            val ids = playable(currentIds())
            if (ids.isEmpty()) return@launch
            playIds(ids, 0, shuffle)
        }
    }

    fun playNext(copyId: String) {
        viewModelScope.launch(Dispatchers.Main) {
            if (copyId in hiddenNow()) return@launch
            player.playNext(CopyId(copyId))
        }
    }

    fun addToQueue(copyId: String) {
        viewModelScope.launch(Dispatchers.Main) {
            if (copyId in hiddenNow()) return@launch
            player.addToQueue(CopyId(copyId))
        }
    }

    fun remove(position: Int) {
        val id = playlistId ?: return
        if (mutable.value.editing) {
            mutable.update { state ->
                val kept = state.editSongs.filterNot { it.position == position }
                state.copy(editSongs = kept.mapIndexed { index, song -> song.copy(position = index) })
            }
        }
        viewModelScope.launch {
            withContext(ioDispatcher) { playlists.removeAt(PlaylistId(id), position) }
        }
    }

    fun move(fromIndex: Int, toIndex: Int) {
        val id = playlistId ?: return
        if (!mutable.value.editing) return
        val songs = mutable.value.editSongs.toMutableList()
        val target = reorderTarget(fromIndex, toIndex, songs.size) ?: return
        val fromPosition = songs[fromIndex].position
        val toPosition = songs[target].position
        val movedSong = songs.removeAt(fromIndex)
        songs.add(target, movedSong)
        pendingMoves += 1
        mutable.update { it.copy(editSongs = songs.mapIndexed { index, song -> song.copy(position = index) }) }
        viewModelScope.launch {
            var failed = false
            try {
                moveLock.withLock {
                    withContext(ioDispatcher) { playlists.move(PlaylistId(id), fromPosition, toPosition) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
            } finally {
                pendingMoves -= 1
                if (failed && pendingMoves == 0) {
                    val rows = withContext(ioDispatcher) { playlists.tracks(PlaylistId(id)) }
                    mutable.update { it.copy(editSongs = rows.map { row -> row.toUi() }) }
                }
            }
        }
    }

    fun moveUp(position: Int) = moveByPosition(position, -1)

    fun moveDown(position: Int) = moveByPosition(position, 1)

    fun rename(name: String) {
        val id = playlistId ?: return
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

    fun delete() {
        val id = playlistId ?: return
        viewModelScope.launch {
            withContext(ioDispatcher) { playlists.delete(PlaylistId(id)) }
            mutable.update { it.copy(deleted = true) }
        }
    }

    suspend fun export(): String? {
        val id = playlistId ?: return null
        return withContext(ioDispatcher) { playlists.exportM3u(PlaylistId(id)) }
    }

    private fun moveByPosition(position: Int, delta: Int) {
        val id = playlistId ?: return
        if (mutable.value.editing) {
            val songs = mutable.value.editSongs
            val index = songs.indexOfFirst { it.position == position }
            val targetIndex = index + delta
            if (index < 0 || targetIndex !in songs.indices) return
            move(index, targetIndex)
            return
        }
        val target = position + delta
        if (target < 0) return
        viewModelScope.launch {
            withContext(ioDispatcher) { playlists.move(PlaylistId(id), position, target) }
        }
    }

    private suspend fun currentIds(): List<CopyId> {
        val local = mutable.value.editSongs
        if (mutable.value.editing && local.isNotEmpty()) return local.map { CopyId(it.copyId) }
        return listedIds()
    }

    private suspend fun hiddenNow(): Set<String> = withContext(ioDispatcher) { hiddenCopyIds() }

    private suspend fun playable(ids: List<CopyId>): List<CopyId> {
        val hidden = hiddenNow()
        if (hidden.isEmpty()) return ids
        return ids.filter { it.value !in hidden }
    }

    private suspend fun listedIds(): List<CopyId> = withContext(ioDispatcher) {
        val sort = trackSort.first()
        val facts = songFacts.first()
        val list = smart
        if (list != null) {
            val rows = queries.rows(list)
            if (sort == null) {
                rows.map { CopyId(it.copyId) }
            } else {
                orderByTracks(rows, sort.toListSort(), sortingCollator()) { row ->
                    row.toSortable(facts[row.copyId])
                }.map { CopyId(it.copyId) }
            }
        } else if (sort == null) {
            playlistId?.let { playlists.trackIds(PlaylistId(it)) }.orEmpty()
        } else {
            val tracks = playlistId?.let { playlists.tracks(PlaylistId(it)) }.orEmpty()
            orderByTracks(tracks, sort.toListSort(), sortingCollator()) { track ->
                track.toSortable(facts[track.copyId.value])
            }.map { it.copyId }
        }
    }

    private fun playIds(ids: List<CopyId>, index: Int, shuffle: Boolean) {
        val contextId = smart?.let { "smart:${it.route}" } ?: playlistId ?: return
        player.play(
            PlayRequest(
                copyIds = ids,
                startIndex = index,
                contextLabel = contextId,
                shuffle = shuffle,
                context = QueueContext.Playlist(contextId),
            ),
        )
    }
}

private fun PlaylistTrack.toUi(): PlaylistSongUi = PlaylistSongUi(
    position = position,
    copyId = copyId.value,
    clusterKey = clusterKey,
    title = title.orEmpty(),
    durationMs = durationMs,
    source = if (locator.startsWith("nava://telegram/")) FavoriteSource.Telegram else FavoriteSource.Local,
    mediaStoreAlbumId = mediaStoreAlbumId,
    mediaStoreId = mediaStoreId,
)

private fun SmartPlaylistRow.toUi(index: Int): PlaylistSongUi = PlaylistSongUi(
    position = index,
    copyId = copyId,
    clusterKey = clusterKey,
    title = title,
    durationMs = null,
    source = if (sourceKind.equals("telegram", ignoreCase = true)) FavoriteSource.Telegram else FavoriteSource.Local,
    mediaStoreAlbumId = mediaStoreAlbumId,
    mediaStoreId = mediaStoreId,
)
