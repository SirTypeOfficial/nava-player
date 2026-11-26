// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.library.FavoritesRepository
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.PlaylistRepository
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.model.userMessageKey
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.queuePlaylistDraft
import io.github.sirtypeofficial.nava.player.PlayerState
import io.github.sirtypeofficial.nava.player.QueueOrigin
import io.github.sirtypeofficial.nava.player.RepeatMode
import io.github.sirtypeofficial.nava.player.SleepTimer
import io.github.sirtypeofficial.nava.player.SleepTimerMode
import io.github.sirtypeofficial.nava.settings.AudioSettings
import io.github.sirtypeofficial.nava.settings.LrcLibOutcome
import io.github.sirtypeofficial.nava.settings.LrcLibQuery
import io.github.sirtypeofficial.nava.settings.Lyrics
import io.github.sirtypeofficial.nava.settings.LyricsLoad
import io.github.sirtypeofficial.nava.settings.LyricsRequest
import io.github.sirtypeofficial.nava.settings.LyricsResultStore
import io.github.sirtypeofficial.nava.settings.LyricsSource
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.SleepTimerPreference
import io.github.sirtypeofficial.nava.settings.TrackLyricsReader
import io.github.sirtypeofficial.nava.settings.loadTrackLyrics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    val sourceKind: SourceKind = SourceKind.MediaStore,
    val mediaStoreAlbumId: Long? = null,
    val mediaStoreId: Long? = null,
    val documentUri: String? = null,
    val albumLibraryId: String? = null,
    val artistLibraryId: String? = null,
    val folder: String = "",
    val codec: AudioCodec = AudioCodec.Unknown,
    val bitrateBps: Int? = null,
    val sizeBytes: Long? = null,
    val location: String = "",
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
    val sleepMode: SleepTimerMode = SleepTimerMode.Off,
    val sleepDeadlineEpochMs: Long? = null,
    val sleepFade: Boolean = false,
    val sleepPreference: SleepTimerPreference = SleepTimerPreference(),
    val copyId: String? = null,
    val source: SourceKind = SourceKind.MediaStore,
    val albumLibraryId: String? = null,
    val artistLibraryId: String? = null,
    val mediaStoreId: Long? = null,
    val documentUri: String? = null,
    val speed: Float = 1f,
    val pitch: Float = 1f,
    val autoplay: Boolean = true,
    val stopAtEnd: Boolean = false,
    val contextLabel: String? = null,
    val folder: String = "",
)

data class SleepTimerActions(
    val startMinutes: (Int) -> Unit,
    val startEndOfTrack: () -> Unit,
    val setFade: (Boolean) -> Unit,
    val extend: () -> Unit,
    val cancel: () -> Unit,
)

class NowPlayingViewModel(
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val favorites: FavoritesRepository? = null,
    private val sleep: SleepTimer = SleepTimer(clock = { 0L }),
    private val settings: SettingsRepository? = null,
    private val playlists: PlaylistRepository? = null,
    private val clock: () -> Long = System::currentTimeMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val lyricsReader: TrackLyricsReader? = null,
    private val lyricsOnline: (suspend (LrcLibQuery) -> LrcLibOutcome)? = null,
    private val lyricsStore: LyricsResultStore? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(NowPlayingUiState())
    val state: StateFlow<NowPlayingUiState> = _state.asStateFlow()

    private var latestPlayer: PlayerState = player.state.value
    private var songs: Map<String, LibraryRow> = emptyMap()
    private var favoriteKeys: Set<String> = emptySet()
    private var currentCluster: String? = null
    private var currentSource: FavoriteSource = FavoriteSource.Local
    private var sleepPreferenceTouched = false
    private val sleepWrite = Mutex()
    private val _lyrics = MutableStateFlow(LyricsUiState())
    val lyrics: StateFlow<LyricsUiState> = _lyrics.asStateFlow()
    private val lyricsCache = LyricsCache()
    private var lyricsJob: Job? = null
    private var loadGeneration = 0
    private var loadingKey: String? = null
    private var lyricsMode = LyricsSource.OfflineOnly
    private var playing: PlayingLyricsTarget? = null
    private var audio = AudioSettings()

    init {
        viewModelScope.launch {
            player.state.collect { playerState ->
                latestPlayer = playerState
                _state.value = reduce(playerState, songs, clock())
            }
        }
        viewModelScope.launch {
            repository.observeSongs().collect { rows ->
                val next = HashMap<String, LibraryRow>(rows.size)
                for (row in rows) next[row.copy.id.value] = row
                val previous = songs
                var same = previous.isNotEmpty()
                if (same) {
                    for (entry in latestPlayer.queue) {
                        val id = entry.copyId.value
                        if (previous[id] !== next[id]) {
                            same = false
                            break
                        }
                    }
                }
                songs = next
                // A hide that leaves every queued row as the same object must not rebuild the queue list.
                if (same) return@collect
                _state.value = reduce(latestPlayer, next, _state.value.sampledAtMs)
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
        viewModelScope.launch {
            sleep.state.collect { timer ->
                _state.value = _state.value.copy(
                    sleepMode = timer.mode,
                    sleepDeadlineEpochMs = timer.deadlineEpochMs,
                    sleepFade = timer.fade,
                )
            }
        }
        val settingsRepository = settings
        if (settingsRepository != null) {
            viewModelScope.launch {
                settingsRepository.sleepTimer.collect { incoming ->
                    if (!sleepPreferenceTouched) {
                        _state.value = _state.value.copy(sleepPreference = incoming)
                    }
                }
            }
            viewModelScope.launch {
                settingsRepository.audioSettings.collect { incoming ->
                    audio = incoming
                    _state.value = _state.value.copy(speed = incoming.speed, pitch = incoming.pitch)
                }
            }
            viewModelScope.launch {
                settingsRepository.autoplay.collect { enabled -> player.setAutoplay(enabled) }
            }
            viewModelScope.launch {
                settingsRepository.lyricsSource.collect { incoming ->
                    val changed = incoming != lyricsMode
                    lyricsMode = incoming
                    if (changed) refreshLyrics()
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

    fun setAutoplay(enabled: Boolean) {
        player.setAutoplay(enabled)
        val repository = settings ?: return
        viewModelScope.launch {
            withContext(ioDispatcher) { repository.setAutoplay(enabled) }
        }
    }

    fun setStopAtEnd(enabled: Boolean) = player.setStopAtEnd(enabled)

    fun clearContinuing() = player.clearUpcomingContext()

    fun saveUpcoming(fallbackName: String) {
        val repository = playlists ?: return
        val playing = player.state.value
        val draft = queuePlaylistDraft(
            playing.contextLabel,
            fallbackName,
            playing.queue,
            playing.currentIndex,
        ) ?: return
        viewModelScope.launch {
            withContext(ioDispatcher) {
                val id = repository.create(draft.name)
                repository.addCopies(id, draft.copyIds)
            }
        }
    }

    fun jumpTo(index: Int) = player.jumpTo(index)

    fun move(from: Int, to: Int) = player.move(from, to)

    fun removeAt(index: Int) = player.removeAt(index)

    fun playNextAt(index: Int) {
        val id = _state.value.queue.getOrNull(index)?.copyId ?: return
        viewModelScope.launch(Dispatchers.Main) { player.playNext(CopyId(id)) }
    }

    fun addToQueueAt(index: Int) {
        val id = _state.value.queue.getOrNull(index)?.copyId ?: return
        viewModelScope.launch(Dispatchers.Main) { player.addToQueue(CopyId(id)) }
    }

    fun retry() {
        if (!player.state.value.isPlaying) player.toggle()
    }

    fun startSleepMinutes(minutes: Int) {
        val fade = _state.value.sleepPreference.fade
        if (!sleep.startMinutes(minutes, fade)) return
        rememberSleep(SleepTimerPreference(minutes = minutes, endOfTrack = false, fade = fade))
    }

    fun startSleepEndOfTrack() {
        val fade = _state.value.sleepPreference.fade
        val mediaId = _state.value.queue.getOrNull(_state.value.currentIndex)?.copyId
        sleep.startEndOfTrack(fade, mediaId)
        rememberSleep(_state.value.sleepPreference.copy(endOfTrack = true, fade = fade))
    }

    fun setSleepFade(enabled: Boolean) {
        sleep.setFade(enabled)
        rememberSleep(_state.value.sleepPreference.copy(fade = enabled))
    }

    fun extendSleep() = sleep.extend()

    fun cancelSleep() = sleep.cancel()

    fun setSpeed(speed: Float) = writeAudio { it.copy(speed = speed) }

    fun setPitch(pitch: Float) = writeAudio { it.copy(pitch = pitch) }

    private fun writeAudio(block: (AudioSettings) -> AudioSettings) {
        val repository = settings ?: return
        val next = block(audio)
        audio = next
        _state.value = _state.value.copy(speed = next.speed, pitch = next.pitch)
        viewModelScope.launch {
            withContext(ioDispatcher) { repository.setAudioSettings(next) }
        }
    }

    fun showLyrics() = refreshLyrics(opening = true)

    fun hideLyrics() {
        loadGeneration += 1
        lyricsJob?.cancel()
        loadingKey = null
        _lyrics.value = LyricsUiState()
    }

    private fun noteTrack(copyId: String?, row: LibraryRow?) {
        val previous = playing
        if (copyId != null && copyId == previous?.copyId && row == null) return
        val next = copyId?.let { id ->
            val same = previous?.takeIf { it.copyId == id }
            PlayingLyricsTarget(
                copyId = id,
                source = row?.copy?.source ?: sourceHint(id),
                path = if (row != null) row.locatorSummary else same?.path.orEmpty(),
                title = if (row != null) row.copy.title else same?.title.orEmpty(),
                artist = if (row != null) row.copy.artists.joinToString() else same?.artist.orEmpty(),
                album = if (row != null) row.copy.album.orEmpty() else same?.album.orEmpty(),
                durationMs = when {
                    row != null && row.copy.durationMs > 0L -> row.copy.durationMs
                    same != null && same.durationMs > 0L -> same.durationMs
                    else -> latestPlayer.durationMs.coerceAtLeast(0L)
                },
            )
        }
        val changed = next != previous
        playing = next
        if (!changed || _lyrics.value.phase == LyricsPhase.Closed) return
        if (next == null) hideLyrics() else refreshLyrics()
    }

    private fun sourceHint(copyId: String?): SourceKind = when {
        copyId?.startsWith("tg:") == true -> SourceKind.Telegram
        copyId?.startsWith("saf:") == true -> SourceKind.Saf
        else -> SourceKind.MediaStore
    }

    private fun refreshLyrics(opening: Boolean = false) {
        val visible = opening || _lyrics.value.phase != LyricsPhase.Closed
        if (!visible) return
        val current = playing
        if (current == null) {
            loadGeneration += 1
            lyricsJob?.cancel()
            loadingKey = null
            _lyrics.value = LyricsUiState(phase = LyricsPhase.Empty)
            return
        }
        val key = lyricsMemoryKey(lyricsMode, current)
        when (val hit = lyricsCache.lookup(key)) {
            is LyricsHit.Hit -> {
                loadGeneration += 1
                lyricsJob?.cancel()
                loadingKey = null
                publishLyrics(current.copyId, hit.lyrics)
                return
            }
            LyricsHit.Miss -> Unit
        }
        if (loadingKey == key && _lyrics.value.phase == LyricsPhase.Loading) return
        val generation = ++loadGeneration
        loadingKey = key
        val mode = lyricsMode
        _lyrics.value = LyricsUiState(phase = LyricsPhase.Loading, copyId = current.copyId)
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            val loaded = try {
                withContext(ioDispatcher) {
                    loadTrackLyrics(
                        request = LyricsRequest(
                            source = current.source,
                            copyId = current.copyId,
                            path = current.path,
                            title = current.title,
                            artist = current.artist,
                            album = current.album,
                            durationMs = current.durationMs,
                        ),
                        mode = mode,
                        offline = lyricsReader,
                        online = lyricsOnline,
                        store = lyricsStore,
                        nowMs = clock(),
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                LyricsLoad.Unavailable
            }
            if (loaded !is LyricsLoad.Unavailable) {
                lyricsCache.put(key, (loaded as? LyricsLoad.Found)?.lyrics)
            }
            if (generation != loadGeneration || _lyrics.value.phase == LyricsPhase.Closed) return@launch
            loadingKey = null
            publishLyrics(current.copyId, (loaded as? LyricsLoad.Found)?.lyrics)
        }
    }

    private fun publishLyrics(copyId: String, parsed: Lyrics?) {
        _lyrics.value = when {
            parsed == null -> LyricsUiState(phase = LyricsPhase.Empty, copyId = copyId)
            parsed.instrumental -> LyricsUiState(
                phase = LyricsPhase.Ready,
                copyId = copyId,
                fromLrcLib = true,
                instrumental = true,
            )
            else -> LyricsUiState(
                phase = LyricsPhase.Ready,
                copyId = copyId,
                lines = parsed.lines,
                synced = parsed.synced,
                fromLrcLib = parsed.fromLrcLib,
            )
        }
    }

    private fun rememberSleep(value: SleepTimerPreference) {
        sleepPreferenceTouched = true
        _state.value = _state.value.copy(sleepPreference = value)
        val repository = settings ?: return
        viewModelScope.launch {
            sleepWrite.withLock {
                withContext(ioDispatcher) { repository.setSleepTimer(_state.value.sleepPreference) }
            }
        }
    }

    private fun reduce(playerState: PlayerState, library: Map<String, LibraryRow>, sampledAt: Long): NowPlayingUiState {
        val index = playerState.currentIndex
        val current = playerState.queue.getOrNull(index)
        val row = current?.let { library[it.copyId.value] }
        val cluster = row?.copy?.clusterId?.value ?: row?.copy?.id?.value
        currentCluster = cluster
        currentSource = if (row?.copy?.source == SourceKind.Telegram) FavoriteSource.Telegram else FavoriteSource.Local
        noteTrack(current?.copyId?.value, row)
        val previous = _state.value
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
            sleepMode = previous.sleepMode,
            sleepDeadlineEpochMs = previous.sleepDeadlineEpochMs,
            sleepFade = previous.sleepFade,
            sleepPreference = previous.sleepPreference,
            copyId = current?.copyId?.value,
            source = row?.copy?.source ?: sourceHint(current?.copyId?.value),
            albumLibraryId = row?.albumLibraryId,
            artistLibraryId = row?.artistLibraryId,
            mediaStoreId = row?.mediaStoreId,
            documentUri = row?.documentUri,
            speed = previous.speed,
            pitch = previous.pitch,
            autoplay = playerState.autoplay,
            stopAtEnd = playerState.stopAtEnd,
            contextLabel = playerState.contextLabel,
            folder = row?.folder.orEmpty(),
            queue = queueItems(playerState, library, previous.queue),
        )
    }

    /**
     * A one-item removal keeps the other row models. Rebuilding every row allocates a full
     * playlist on the main thread, which is what stalled Hide on a multi-thousand-song queue.
     */
    private fun queueItems(
        playerState: PlayerState,
        library: Map<String, LibraryRow>,
        previous: List<QueueItemUi>,
    ): List<QueueItemUi> {
        val entries = playerState.queue
        val index = playerState.currentIndex
        if (previous.size == entries.size + 1) {
            val reused = ArrayList<QueueItemUi>(entries.size)
            var oldIndex = 0
            var skipped = 0
            for (itemIndex in entries.indices) {
                val entryId = entries[itemIndex].entryId
                while (oldIndex < previous.size && previous[oldIndex].entryId != entryId) {
                    skipped++
                    oldIndex++
                    if (skipped > 1) break
                }
                if (skipped > 1 || oldIndex >= previous.size) {
                    reused.clear()
                    break
                }
                val old = previous[oldIndex]
                val current = itemIndex == index
                reused.add(
                    if (old.index == itemIndex && old.current == current) old
                    else old.copy(index = itemIndex, current = current),
                )
                oldIndex++
            }
            if (reused.size == entries.size) {
                while (oldIndex < previous.size) {
                    skipped++
                    oldIndex++
                }
                if (skipped == 1) return reused
            }
        }
        return entries.mapIndexed { itemIndex, entry ->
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
                sourceKind = song?.copy?.source ?: SourceKind.MediaStore,
                mediaStoreAlbumId = song?.mediaStoreAlbumId,
                mediaStoreId = song?.mediaStoreId,
                documentUri = song?.documentUri,
                albumLibraryId = song?.albumLibraryId,
                artistLibraryId = song?.artistLibraryId,
                folder = song?.folder.orEmpty(),
                codec = song?.copy?.codec ?: AudioCodec.Unknown,
                bitrateBps = song?.copy?.bitrateBps,
                sizeBytes = song?.copy?.sizeBytes,
                location = song?.locatorSummary.orEmpty(),
            )
        }
    }
}

private data class PlayingLyricsTarget(
    val copyId: String,
    val source: SourceKind,
    val path: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
)

private fun lyricsMemoryKey(mode: LyricsSource, target: PlayingLyricsTarget): String {
    val modeKey = when (mode) {
        LyricsSource.OfflineOnly -> "offline"
        LyricsSource.OfflineAndOnline -> "online"
    }
    return "$modeKey\u0000${target.copyId}\u0000${target.path}\u0000${target.title}" +
        "\u0000${target.artist}\u0000${target.album}\u0000${target.durationMs}"
}
