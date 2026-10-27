// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.local.ScanProgress
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.model.ErrorArea
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.NoopCrashReporter
import io.github.sirtypeofficial.nava.model.reportSanitized
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.ui.playback.playVisible
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import io.github.sirtypeofficial.nava.ui.access.DevicePermissions
import io.github.sirtypeofficial.nava.ui.access.LibraryScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LibraryTab { Songs, Albums, Artists, Playlists }

enum class AccessState { NeedsPermission, Ready }

data class LibraryUiState(
    val access: AccessState = AccessState.NeedsPermission,
    val tab: LibraryTab = LibraryTab.Songs,
    val songs: List<LibraryRow> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val loading: Boolean = true,
    val scanning: Boolean = false,
    val scanDone: Int = 0,
    val scanTotal: Int = 0,
    val songSort: SongSort = SongSort(),
    val scanFailed: Boolean = false,
)

class LibraryViewModel(
    private val repository: LibraryRepository,
    private val player: PlayerController,
    private val permissions: DevicePermissions,
    private val scanner: LibraryScanner,
    private val settings: SettingsRepository,
    private val crashReporter: CrashReporter = NoopCrashReporter,
) : ViewModel() {
    private val _state = MutableStateFlow(LibraryUiState())
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()
    private var nextUp = NextUpRule.SameContext
    private var songSort = SongSort()

    init {
        if (permissions.audioGranted()) {
            _state.update { it.copy(access = AccessState.Ready) }
            refresh(SyncReason.ColdStart)
        } else {
            _state.update { it.copy(access = AccessState.NeedsPermission, loading = false, scanFailed = false) }
        }
        viewModelScope.launch {
            scanner.scanProgress.collect { progress ->
                _state.update { current ->
                    when (progress) {
                        ScanProgress.Idle -> current.copy(scanning = false, scanDone = 0, scanTotal = 0)
                        is ScanProgress.Scanning -> current.copy(
                            scanning = true,
                            scanDone = progress.done,
                            scanTotal = progress.total,
                            loading = false,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            settings.nextUpRule.collect { nextUp = NextUpRule.fromKey(it) }
        }
        viewModelScope.launch {
            combine(
                repository.observeSongs(),
                repository.observeAlbums(),
                repository.observeArtists(),
                settings.hideDuplicates,
                settings.songSort,
            ) { songs, albums, artists, hide, sort ->
                val visible = if (hide) songs.filter { it.isPreferred } else songs
                LibraryLists(sortedSongs(visible, sort), albums, artists, sort)
            }.collect { lists ->
                songSort = lists.sort
                _state.update {
                    it.copy(
                        songs = lists.songs,
                        albums = lists.albums,
                        artists = lists.artists,
                        songSort = lists.sort,
                    )
                }
            }
        }
    }

    fun onPermissionResult(audioGranted: Boolean) {
        if (!audioGranted) {
            _state.update { it.copy(access = AccessState.NeedsPermission, loading = false, scanning = false, scanFailed = false) }
            return
        }
        val alreadyReady = _state.value.access == AccessState.Ready
        _state.update { it.copy(access = AccessState.Ready) }
        if (!alreadyReady) refresh(SyncReason.AfterPermission)
    }

    fun selectTab(tab: LibraryTab) {
        _state.update { it.copy(tab = tab) }
    }

    fun retryScan() = refresh(SyncReason.UserRefresh)

    fun setSongSort(sort: SongSort) {
        viewModelScope.launch { settings.setSongSort(sort) }
    }

    fun playAt(index: Int) {
        player.playVisible(
            visible = _state.value.songs,
            index = index,
            rule = nextUp,
            context = QueueContext.Library(songSort.token()),
            library = _state.value.songs,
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

    private fun refresh(reason: SyncReason) {
        viewModelScope.launch {
            _state.update { it.copy(loading = false, scanFailed = false) }
            try {
                scanner.scan(reason)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // A failed scan (revoked permission, provider crash) must never take the app down.
                crashReporter.reportSanitized(ErrorArea.Scan, e)
                _state.update { it.copy(scanning = false, scanFailed = true) }
            }
        }
    }
}

private data class LibraryLists(
    val songs: List<LibraryRow>,
    val albums: List<Album>,
    val artists: List<Artist>,
    val sort: SongSort,
)
