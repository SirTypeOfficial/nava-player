// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.library.FavoritesRepository
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.model.userMessageKey
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.PlayerState
import io.github.sirtypeofficial.nava.player.QueueOrigin
import io.github.sirtypeofficial.nava.player.RepeatMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QueueItemUi(
    val entryId: String,
    val index: Int,
    val copyId: String,
    val clusterKey: String,
    val source: FavoriteSource,
    val title: String,
    val artist: String,
    val current: Boolean,
    val userQueued: Boolean,
)

data class NowPlayingUiState(
    val hasTrack: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val sampledAtMs: Long = 0,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.Off,
    val errorKey: String? = null,
    val currentIndex: Int = -1,
    val queue: List<QueueItemUi> = emptyList(),
    val mediaStoreAlbumId: Long? = null,
    val favorite: Boolean = false,
)

class NowPlayingViewModel(
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val favorites: FavoritesRepository? = null,
    private val clock: () -> Long = System::currentTimeMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _state = MutableStateFlow(NowPlayingUiState())
    val state: StateFlow<NowPlayingUiState> = _state.asStateFlow()

    private var latestPlayer: PlayerState = player.state.value
    private var songs: Map<String, LibraryRow> = emptyMap()
    private var favoriteKeys: Set<String> = emptySet()
    private var currentCluster: String? = null
    private var currentSource: FavoriteSource = FavoriteSource.Local

    init {
        viewModelScope.launch {
            player.state.collect { playerState ->
                latestPlayer = playerState
                _state.value = reduce(playerState, songs, clock())
            }
        }
        viewModelScope.launch {
            repository.observeSongs().collect { rows ->
                songs = rows.associateBy { it.copy.id.value }
                _state.value = reduce(latestPlayer, songs, _state.value.sampledAtMs)
            }
        }
        val favoritesRepository = favorites
        if (favoritesRepository != null) {
            viewModelScope.launch {
                favoritesRepository.observe().collect { keys ->
                    favoriteKeys = keys
                    _state.value = reduce(latestPlayer, songs, _state.value.sampledAtMs)
                }
            }
        }
    }

    fun toggleFavorite() {
        val repository = favorites ?: return
        val cluster = currentCluster ?: return
        val source = currentSource
        viewModelScope.launch {
            withContext(ioDispatcher) { repository.toggle(cluster, source) }
        }
    }

    fun toggle() = player.toggle()

    fun previous() = player.previous()

    fun next() = player.next()

    fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    fun setShuffle(enabled: Boolean) = player.setShuffle(enabled)

    fun cycleRepeat() = player.cycleRepeat()

    fun jumpTo(index: Int) = player.jumpTo(index)

    fun move(from: Int, to: Int) = player.move(from, to)

    fun removeAt(index: Int) = player.removeAt(index)

    fun playNextAt(index: Int) {
        val id = _state.value.queue.getOrNull(index)?.copyId ?: return
        player.playNext(CopyId(id))
    }

    fun addToQueueAt(index: Int) {
        val id = _state.value.queue.getOrNull(index)?.copyId ?: return
        player.addToQueue(CopyId(id))
    }

    fun retry() {
        if (!player.state.value.isPlaying) player.toggle()
    }

    private fun reduce(playerState: PlayerState, library: Map<String, LibraryRow>, sampledAt: Long): NowPlayingUiState {
        val index = playerState.currentIndex
        val current = playerState.queue.getOrNull(index)
        val row = current?.let { library[it.copyId.value] }
        val cluster = row?.copy?.clusterId?.value ?: row?.copy?.id?.value
        currentCluster = cluster
        currentSource = if (row?.copy?.source == SourceKind.Telegram) FavoriteSource.Telegram else FavoriteSource.Local
        return NowPlayingUiState(
            hasTrack = current != null,
            title = row?.copy?.title.orEmpty(),
            artist = row?.copy?.artists?.joinToString().orEmpty(),
            isPlaying = playerState.isPlaying,
            positionMs = playerState.positionMs,
            durationMs = playerState.durationMs,
            sampledAtMs = sampledAt,
            shuffle = playerState.shuffle,
            repeat = playerState.repeat,
            errorKey = playerState.error?.userMessageKey(),
            currentIndex = index,
            mediaStoreAlbumId = row?.mediaStoreAlbumId,
            favorite = cluster != null && cluster in favoriteKeys,
            queue = playerState.queue.mapIndexed { itemIndex, entry ->
                val song = library[entry.copyId.value]
                QueueItemUi(
                    entryId = entry.entryId,
                    index = itemIndex,
                    copyId = entry.copyId.value,
                    clusterKey = song?.copy?.clusterId?.value ?: entry.copyId.value,
                    source = if (song?.copy?.source == SourceKind.Telegram) FavoriteSource.Telegram else FavoriteSource.Local,
                    title = song?.copy?.title.orEmpty(),
                    artist = song?.copy?.artists?.joinToString().orEmpty(),
                    current = itemIndex == index,
                    userQueued = entry.origin == QueueOrigin.UserQueue,
                )
            },
        )
    }
}
