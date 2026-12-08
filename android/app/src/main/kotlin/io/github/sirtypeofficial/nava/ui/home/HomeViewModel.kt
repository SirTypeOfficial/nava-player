// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.Greeting
import io.github.sirtypeofficial.nava.library.HomeItem
import io.github.sirtypeofficial.nava.library.HomeRepository
import io.github.sirtypeofficial.nava.library.HomeShelf
import io.github.sirtypeofficial.nava.library.LibrarySummary
import io.github.sirtypeofficial.nava.library.UserPlaylist
import io.github.sirtypeofficial.nava.local.ScanProgress
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.access.DevicePermissions
import io.github.sirtypeofficial.nava.ui.access.LibraryScanner
import io.github.sirtypeofficial.nava.ui.access.scanAfterResume
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val needsPermission: Boolean = false,
    val scanning: Boolean = false,
    val scannedSongs: Int = 0,
    val greeting: Greeting = Greeting.Night,
    val shelves: List<HomeShelf> = emptyList(),
    val accentAlbumId: Long? = null,
    val showTelegramMusic: Boolean = false,
    val playing: Boolean = false,
) {
    val empty: Boolean get() = !loading && !failed && shelves.isEmpty()
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val home: HomeRepository,
    private val librarySignals: Flow<LibrarySummary>,
    private val playlistSignals: Flow<List<UserPlaylist>>,
    private val favoriteSignals: Flow<Set<String>>,
    private val player: PlayerController,
    private val scanner: LibraryScanner,
    private val permissions: DevicePermissions,
    private val ioDispatcher: CoroutineDispatcher,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val zoneOffsetMinutes: (Long) -> Int = { epoch -> TimeZone.getDefault().getOffset(epoch) / 60_000 },
    private val hideDuplicates: Flow<Boolean> = flowOf(true),
    private val telegramPrompt: Flow<Boolean> = flowOf(false),
    private val settings: SettingsRepository? = null,
    private val onLibraryReady: () -> Unit = {},
    private val statsChanges: Flow<Any?> = flowOf(null),
) : ViewModel() {
    private val ticks = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val mutable = MutableStateFlow(HomeUiState())
    private var libraryReadyReported = false
    private var hideCopies = true
    val state: StateFlow<HomeUiState> = mutable.asStateFlow()

    init {
        viewModelScope.launch {
            scanner.scanProgress.collect { progress ->
                mutable.update { current ->
                    when (progress) {
                        ScanProgress.Idle -> current.copy(scanning = false, scannedSongs = 0)
                        is ScanProgress.Scanning -> current.copy(
                            scanning = true,
                            scannedSongs = if (progress.phase == 1) progress.done else current.scannedSongs,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            telegramPrompt.collect { show -> mutable.update { it.copy(showTelegramMusic = show) } }
        }
        if (permissions.audioGranted()) {
            viewModelScope.launch { scanner.scan(SyncReason.ColdStart) }
        } else {
            mutable.update { it.copy(needsPermission = true) }
        }
        viewModelScope.launch {
            combine(
                librarySignals,
                playlistSignals,
                favoriteSignals,
                hideDuplicates,
                ticks.onStart { emit(Unit) },
            ) { _, _, _, hide, _ -> hide }
                .collectLatest { hide ->
                    hideCopies = hide
                    reload()
                }
        }
        viewModelScope.launch {
            statsChanges.drop(1).collect { refresh() }
        }
        viewModelScope.launch {
            player.state
                .map { it.isPlaying }
                .distinctUntilChanged()
                .collect { playing -> mutable.update { it.copy(playing = playing) } }
        }
    }

    fun refresh() {
        ticks.tryEmit(Unit)
    }

    /** Re-check audio access. A grant made in system Settings starts a scan. */
    fun onResume() {
        val granted = permissions.audioGranted()
        val wasGranted = !mutable.value.needsPermission
        mutable.update { it.copy(needsPermission = !granted) }
        if (scanAfterResume(wasGranted, granted)) {
            viewModelScope.launch {
                scanner.scan(SyncReason.AfterPermission)
                refresh()
            }
        } else {
            refresh()
        }
    }

    fun consumePermissionRequest() {
        mutable.update { it.copy(needsPermission = false) }
    }

    fun onPermissionResult(granted: Boolean) {
        mutable.update { it.copy(needsPermission = !granted) }
        if (!granted) return
        viewModelScope.launch {
            scanner.scan(SyncReason.AfterPermission)
            refresh()
        }
    }

    fun dismissTelegramMusic() {
        viewModelScope.launch { settings?.setShowTelegramSourcesPrompt(false) }
    }

    fun scan() {
        if (!permissions.audioGranted()) {
            mutable.update { it.copy(needsPermission = true) }
            return
        }
        viewModelScope.launch {
            scanner.scan(SyncReason.UserRefresh)
            refresh()
        }
    }

    fun playTrack(shelfKey: String, copyId: String) {
        val shelf = mutable.value.shelves.find { it.key == shelfKey } ?: return
        val ids = shelf.items.mapNotNull { (it as? HomeItem.Track)?.copyId }
        val index = ids.indexOf(copyId)
        if (index < 0) return
        play(ids, index)
    }

    fun playResume(key: String) {
        val resume = mutable.value.shelves
            .asSequence()
            .flatMap { it.items }
            .filterIsInstance<HomeItem.Resume>()
            .find { it.key == key } ?: return
        if (resume.copyIds.isEmpty()) return
        play(resume.copyIds, resume.startIndex)
    }

    fun playMix(mixKey: String) {
        val mix = mutable.value.shelves
            .asSequence()
            .flatMap { it.items }
            .filterIsInstance<HomeItem.Mix>()
            .find { it.key == mixKey } ?: return
        if (mix.copyIds.isEmpty()) return
        play(mix.copyIds, 0)
    }

    fun playNext(copyId: String) {
        viewModelScope.launch(Dispatchers.Main) { player.playNext(CopyId(copyId)) }
    }

    fun addToQueue(copyId: String) {
        viewModelScope.launch(Dispatchers.Main) { player.addToQueue(CopyId(copyId)) }
    }

    private fun play(ids: List<String>, index: Int) {
        player.play(
            PlayRequest(
                copyIds = ids.map(::CopyId),
                startIndex = index,
                contextLabel = "home",
                shuffle = false,
                context = QueueContext.Library("home"),
            ),
        )
    }

    private suspend fun reload() {
        try {
            val model = withContext(ioDispatcher) { home.load(zoneOffsetMinutes(clock()), hideCopies) }
            mutable.update { current ->
                current.copy(
                    loading = false,
                    failed = false,
                    greeting = model.greeting,
                    shelves = model.shelves,
                    accentAlbumId = model.accentAlbumId,
                )
            }
            reportLibraryReady()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            mutable.update { it.copy(loading = false, failed = true) }
            reportLibraryReady()
        }
    }

    private fun reportLibraryReady() {
        if (libraryReadyReported) return
        libraryReadyReported = true
        onLibraryReady()
    }
}
