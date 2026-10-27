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
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.access.DevicePermissions
import io.github.sirtypeofficial.nava.ui.access.LibraryScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LibraryTab { Songs, Albums, Artists }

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

    init {
        if (permissions.audioGranted()) {
            _state.update { it.copy(access = AccessState.Ready) }
            refresh(SyncReason.ColdStart)
        } else {
            _state.update { it.copy(access = AccessState.NeedsPermission, loading = false) }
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
            combine(
                repository.observeSongs(),
                repository.observeAlbums(),
                repository.observeArtists(),
                settings.hideDuplicates,
            ) { songs, albums, artists, hide ->
                val visible = if (hide) songs.filter { it.isPreferred } else songs
                Triple(visible, albums, artists)
            }.collect { (songs, albums, artists) ->
                _state.update { it.copy(songs = songs, albums = albums, artists = artists) }
            }
        }
    }

    fun onPermissionResult(audioGranted: Boolean) {
        if (!audioGranted) {
            _state.update { it.copy(access = AccessState.NeedsPermission, loading = false, scanning = false) }
            return
        }
        val alreadyReady = _state.value.access == AccessState.Ready
        _state.update { it.copy(access = AccessState.Ready) }
        if (!alreadyReady) refresh(SyncReason.AfterPermission)
    }

    fun selectTab(tab: LibraryTab) {
        _state.update { it.copy(tab = tab) }
    }

    fun playAt(index: Int) {
        val songs = _state.value.songs
        if (index !in songs.indices) return
        player.play(
            PlayRequest(
                copyIds = songs.map { it.copy.id },
                startIndex = index,
                contextLabel = null,
                shuffle = false,
            ),
        )
    }

    private fun refresh(reason: SyncReason) {
        viewModelScope.launch {
            _state.update { it.copy(loading = false) }
            try {
                scanner.scan(reason)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // A failed scan (revoked permission, provider crash) must never take the app down.
                crashReporter.reportSanitized(ErrorArea.Scan, e)
                _state.update { it.copy(scanning = false) }
            }
        }
    }
}
