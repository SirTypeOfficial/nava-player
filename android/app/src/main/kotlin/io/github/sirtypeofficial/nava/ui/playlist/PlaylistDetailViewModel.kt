// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.library.PlaylistDetail
import io.github.sirtypeofficial.nava.library.PlaylistRepository
import io.github.sirtypeofficial.nava.library.PlaylistTrack
import io.github.sirtypeofficial.nava.library.SmartPlaylistRow
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.PlaylistId
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.ui.components.reorderTarget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
)

data class PlaylistDetailUiState(
    val smart: SmartList? = null,
    val title: String = "",
    val songs: List<PlaylistSongUi> = emptyList(),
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
) : ViewModel() {
    private val mutable = MutableStateFlow(PlaylistDetailUiState(smart = smart))
    val state: StateFlow<PlaylistDetailUiState> = mutable.asStateFlow()
    private var pendingMoves = 0
    private var latestDetail: PlaylistDetail? = null
    private val moveLock = Mutex()

    init {
        when {
            smart != null -> reload()
            !playlistId.isNullOrBlank() -> viewModelScope.launch {
                playlists.observe(PlaylistId(playlistId)).collect { detail ->
                    if (detail == null) {
                        pendingMoves = 0
                        latestDetail = null
                        mutable.update { current ->
                            current.copy(missing = true, loading = false, editable = false, songs = emptyList())
                        }
                    } else {
                        latestDetail = detail
                        publishDetail(detail)
                    }
                }
            }
            else -> mutable.update { it.copy(missing = true, loading = false) }
        }
    }

    fun reload() {
        val list = smart ?: return
        viewModelScope.launch {
            val rows = withContext(ioDispatcher) { queries.rows(list) }
            mutable.update {
                it.copy(
                    smart = list,
                    songs = rows.mapIndexed { index, row -> row.toUi(index) },
                    editable = false,
                    missing = false,
                    loading = false,
                )
            }
        }
    }

    fun beginNaming() {
        mutable.update { it.copy(nameError = false, nameSaved = false) }
    }

    fun consumeNameSaved() {
        mutable.update { it.copy(nameSaved = false) }
    }

    fun playAt(index: Int) = play(index, shuffle = false)

    fun playAll(shuffle: Boolean) {
        if (mutable.value.songs.isEmpty()) return
        play(0, shuffle)
    }

    fun playNext(index: Int) {
        val id = mutable.value.songs.getOrNull(index)?.copyId ?: return
        player.playNext(CopyId(id))
    }

    fun addToQueue(index: Int) {
        val id = mutable.value.songs.getOrNull(index)?.copyId ?: return
        player.addToQueue(CopyId(id))
    }

    fun remove(position: Int) {
        val id = playlistId ?: return
        viewModelScope.launch {
            withContext(ioDispatcher) { playlists.removeAt(PlaylistId(id), position) }
        }
    }

    fun move(fromIndex: Int, toIndex: Int) {
        val id = playlistId ?: return
        val songs = mutable.value.songs.toMutableList()
        val target = reorderTarget(fromIndex, toIndex, songs.size) ?: return
        val fromPosition = songs[fromIndex].position
        val toPosition = songs[target].position
        val movedSong = songs.removeAt(fromIndex)
        songs.add(target, movedSong)
        pendingMoves += 1
        mutable.update { it.copy(songs = songs.mapIndexed { index, song -> song.copy(position = index) }) }
        viewModelScope.launch {
            try {
                moveLock.withLock {
                    withContext(ioDispatcher) { playlists.move(PlaylistId(id), fromPosition, toPosition) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The next playlist emission restores the saved order.
            } finally {
                pendingMoves -= 1
                if (pendingMoves == 0) latestDetail?.let(::publishDetail)
            }
        }
    }

    fun moveUp(position: Int) = moveToward(position, -1)

    fun moveDown(position: Int) = moveToward(position, 1)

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

    private fun publishDetail(detail: PlaylistDetail) {
        mutable.update { current ->
            current.copy(
                title = detail.name,
                songs = if (pendingMoves > 0) current.songs else detail.entries.map { it.toUi() },
                editable = true,
                missing = false,
                loading = false,
            )
        }
    }

    private fun moveToward(position: Int, delta: Int) {
        val id = playlistId ?: return
        val songs = mutable.value.songs
        val index = songs.indexOfFirst { it.position == position }
        val targetIndex = index + delta
        if (index < 0 || targetIndex !in songs.indices) return
        val target = songs[targetIndex].position
        viewModelScope.launch {
            withContext(ioDispatcher) { playlists.move(PlaylistId(id), position, target) }
        }
    }

    private fun play(index: Int, shuffle: Boolean) {
        val songs = mutable.value.songs
        if (index !in songs.indices) return
        val contextId = smart?.let { "smart:${it.route}" } ?: playlistId ?: return
        player.play(
            PlayRequest(
                copyIds = songs.map { CopyId(it.copyId) },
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
)

private fun SmartPlaylistRow.toUi(index: Int): PlaylistSongUi = PlaylistSongUi(
    position = index,
    copyId = copyId,
    clusterKey = clusterKey,
    title = title,
    durationMs = null,
    source = if (sourceKind.equals("telegram", ignoreCase = true)) FavoriteSource.Telegram else FavoriteSource.Local,
)
