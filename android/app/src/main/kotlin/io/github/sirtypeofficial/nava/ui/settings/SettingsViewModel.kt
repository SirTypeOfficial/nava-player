// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.designsystem.NavaAnimationIntensity
import io.github.sirtypeofficial.nava.designsystem.NavaCornerScale
import io.github.sirtypeofficial.nava.designsystem.NavaDensity
import io.github.sirtypeofficial.nava.designsystem.NavaDesignStyle
import io.github.sirtypeofficial.nava.designsystem.NavaGlassIntensity
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.PlayStatsRepository
import io.github.sirtypeofficial.nava.local.RescanLibrary
import io.github.sirtypeofficial.nava.local.ScanProgress
import io.github.sirtypeofficial.nava.local.ShizukuAvailability
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.local.isShizukuPlaybackUri
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.player.platform.EqualizerSupport
import io.github.sirtypeofficial.nava.settings.AudioSettings
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.LyricsSource
import io.github.sirtypeofficial.nava.settings.MinTrackDuration
import io.github.sirtypeofficial.nava.settings.ReduceMotionMode
import io.github.sirtypeofficial.nava.settings.ReplayGainMode
import io.github.sirtypeofficial.nava.settings.RowSwipeAction
import io.github.sirtypeofficial.nava.settings.RowSwipeSettings
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.normalizeFolder
import io.github.sirtypeofficial.nava.settings.parentFolder
import io.github.sirtypeofficial.nava.telegram.AuthState
import io.github.sirtypeofficial.nava.ui.access.LibraryScanner
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EqualizerUi(
    val support: EqualizerSupport = EqualizerSupport.Unknown,
    val presets: List<String> = emptyList(),
    val bandCount: Int = 0,
    val levelMin: Int = -1_500,
    val levelMax: Int = 1_500,
)

data class SettingsUiState(
    val hideDuplicates: Boolean = true,
    val duplicateGroups: Int = 0,
    val themeMode: ThemeMode = ThemeMode.Dark,
    val amoled: Boolean = false,
    val style: NavaDesignStyle = NavaDesignStyle.ImmersiveAudio,
    val accent: Int? = null,
    val density: NavaDensity = NavaDensity.Comfortable,
    val animationIntensity: Float = NavaAnimationIntensity.DEFAULT,
    val artworkColors: Boolean = true,
    val artworkBlur: Float = 0.6f,
    val cornerScale: Float = NavaCornerScale.DEFAULT,
    val glassIntensity: Float = NavaGlassIntensity.DEFAULT,
    val reduceMotion: ReduceMotionMode = ReduceMotionMode.FollowSystem,
    val crashReportsEnabled: Boolean = false,
    val crashReportsAvailable: Boolean = false,
    val nextUpRule: NextUpRule = NextUpRule.SameContext,
    val telegram: AuthState = AuthState.Unavailable,
    val audio: AudioSettings = AudioSettings(),
    val libraryScan: LibraryScanFilter = LibraryScanFilter(),
    val knownFolders: List<KnownFolder> = emptyList(),
    val pauseOnBecomingNoisy: Boolean = true,
    val equalizer: EqualizerUi = EqualizerUi(),
    val scanning: Boolean = false,
    val telegramSavedCount: Int = 0,
    val shizuku: ShizukuAvailability = ShizukuAvailability.NotInstalled,
    val shizukuSongs: Int = 0,
    val lyricsSource: LyricsSource = LyricsSource.OfflineOnly,
    val rowSwipe: RowSwipeSettings = RowSwipeSettings(),
)

class SettingsViewModel(
    private val settings: SettingsRepository,
    repository: LibraryRepository,
    private val crashReportsAvailable: Boolean = false,
    telegramAuth: Flow<AuthState> = flowOf(AuthState.Unavailable),
    private val scanner: LibraryScanner? = null,
    private val playStats: PlayStatsRepository? = null,
    equalizer: Flow<EqualizerUi> = flowOf(EqualizerUi()),
    shizukuAvailability: Flow<ShizukuAvailability> = flowOf(ShizukuAvailability.NotInstalled),
    computeContext: CoroutineContext = EmptyCoroutineContext,
) : ViewModel() {
    private val audioGate = Mutex()
    private val swipeGate = Mutex()
    private val scanGate = Mutex()
    private val found = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val foundSongs: Flow<Int> = found
    private var scanJob: Job? = null
    private val rescanLibrary = RescanLibrary { reason ->
        scanner?.scan(reason) ?: io.github.sirtypeofficial.nava.local.SyncReport(0, 0, failed = 1, kept = 0)
    }
    private val artworkLook = combine(
        settings.artworkColors,
        settings.artworkBlur,
        settings.reduceMotion,
        settings.cornerScale,
        settings.glassIntensity,
    ) { colors, blur, motion, corner, glass ->
        ArtworkLook(colors, blur, motion, corner, glass)
    }

    private val personalization = combine(
        settings.designStyle,
        settings.accentOverride,
        settings.density,
        settings.animationIntensity,
    ) { style, accent, density, intensity ->
        Personalization(style, accent, density, intensity)
    }

    private val appearance = combine(
        settings.themeMode,
        settings.amoled,
        personalization,
        artworkLook,
    ) { mode, amoled, personal, art ->
        Appearance(
            mode,
            amoled,
            personal.style,
            personal.accent,
            personal.density,
            personal.intensity,
            art.colors,
            art.blur,
            art.corner,
            art.glass,
            art.motion,
        )
    }

    private val base = combine(
        settings.hideDuplicates,
        repository.observeSummary(),
        appearance,
        settings.crashReportsEnabled,
        settings.nextUpRule,
    ) { hide, summary, look, crashReports, rule ->
        SettingsUiState(
            hideDuplicates = hide,
            duplicateGroups = summary.clusterCount,
            themeMode = look.mode,
            amoled = look.amoled,
            style = look.style,
            accent = look.accent,
            density = look.density,
            animationIntensity = look.animationIntensity,
            artworkColors = look.artworkColors,
            artworkBlur = look.artworkBlur,
            cornerScale = look.cornerScale,
            glassIntensity = look.glassIntensity,
            reduceMotion = look.reduceMotion,
            crashReportsEnabled = crashReports,
            crashReportsAvailable = crashReportsAvailable,
            nextUpRule = NextUpRule.fromKey(rule),
        )
    }

    private val scanningFlow: Flow<Boolean> =
        scanner?.scanProgress?.map { it is ScanProgress.Scanning } ?: flowOf(false)

    private data class SongStats(
        val knownFolders: List<KnownFolder>,
        val telegramSaved: Int,
        val shizukuSongs: Int,
    )

    private val songStats = repository.observeSongs().map { rows ->
        val known = rows.groupingBy { parentFolder(it.locatorSummary) }
            .eachCount()
            .filterKeys { it.isNotEmpty() }
            .map { (path, count) -> KnownFolder(path, count) }
            .sortedBy { it.path }
        val saved = rows.count { it.copy.source == SourceKind.TelegramDownloaded }
        val shizuku = rows.count { isShizukuPlaybackUri(it.documentUri) }
        SongStats(known, saved, shizuku)
    }.flowOn(computeContext)

    private val extras = combine<Boolean, SongStats, EqualizerUi, Boolean, ShizukuAvailability, Extras>(
        settings.pauseOnBecomingNoisy,
        songStats,
        equalizer,
        scanningFlow,
        shizukuAvailability,
    ) { noisy, stats, eq, scanning, availability ->
        Extras(noisy, stats.knownFolders, stats.telegramSaved, eq, scanning, availability, stats.shizukuSongs)
    }

    val state: StateFlow<SettingsUiState> = combine(
        combine(base, telegramAuth, settings.lyricsSource, settings.rowSwipe) { ui, auth, lyrics, swipe ->
            ui.copy(telegram = auth, lyricsSource = lyrics, rowSwipe = swipe)
        },
        settings.audioSettings,
        settings.libraryScan,
        extras,
    ) { ui, audio, scan, extra ->
        ui.copy(
            audio = audio,
            libraryScan = scan,
            pauseOnBecomingNoisy = extra.pauseOnNoisy,
            knownFolders = extra.knownFolders,
            telegramSavedCount = extra.telegramSavedCount,
            equalizer = extra.equalizer,
            scanning = extra.scanning,
            shizuku = extra.shizuku,
            shizukuSongs = extra.shizukuSongs,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsUiState())

    fun setHideDuplicates(enabled: Boolean) {
        viewModelScope.launch { settings.setHideDuplicates(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setAmoled(enabled: Boolean) {
        viewModelScope.launch { settings.setAmoled(enabled) }
    }

    fun setDesignStyle(style: NavaDesignStyle) {
        viewModelScope.launch { settings.setDesignStyle(style) }
    }

    fun setAccentOverride(argb: Int?) {
        viewModelScope.launch { settings.setAccentOverride(argb) }
    }

    fun setDensity(density: NavaDensity) {
        viewModelScope.launch { settings.setDensity(density) }
    }

    fun setAnimationIntensity(intensity: Float) {
        viewModelScope.launch { settings.setAnimationIntensity(intensity) }
    }

    fun setArtworkColors(enabled: Boolean) {
        viewModelScope.launch { settings.setArtworkColors(enabled) }
    }

    fun setArtworkBlur(amount: Float) {
        viewModelScope.launch { settings.setArtworkBlur(amount) }
    }

    fun setCornerScale(scale: Float) {
        viewModelScope.launch { settings.setCornerScale(scale) }
    }

    fun setGlassIntensity(amount: Float) {
        viewModelScope.launch { settings.setGlassIntensity(amount) }
    }

    fun setDisplayedThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            if (mode == ThemeMode.Amoled) {
                settings.setThemeMode(ThemeMode.Amoled)
                settings.setAmoled(true)
            } else {
                settings.setAmoled(false)
                settings.setThemeMode(mode)
            }
        }
    }

    fun setReduceMotion(mode: ReduceMotionMode) {
        viewModelScope.launch { settings.setReduceMotion(mode) }
    }

    fun setCrashReportsEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setCrashReportsEnabled(enabled) }
    }

    fun setNextUpRule(rule: NextUpRule) {
        viewModelScope.launch { settings.setNextUpRule(rule.storageKey()) }
    }

    fun setReplayGain(mode: ReplayGainMode) = updateAudio { it.copy(replayGain = mode) }

    fun setNormalizeUntagged(enabled: Boolean) = updateAudio { it.copy(normalizeUntagged = enabled) }

    fun setPreamp(db: Float) = updateAudio { it.copy(preampDb = db) }

    fun setPreventClipping(enabled: Boolean) = updateAudio { it.copy(preventClipping = enabled) }

    fun setEqualizerEnabled(enabled: Boolean) = updateAudio { it.copy(equalizerEnabled = enabled) }

    fun setEqualizerPreset(index: Int) = updateAudio { it.copy(equalizerPreset = index, equalizerBands = emptyList()) }

    fun setEqualizerBand(index: Int, levelMb: Int) = updateAudio { current ->
        val bands = current.equalizerBands.toMutableList()
        while (bands.size <= index) bands += 0
        bands[index] = levelMb
        current.copy(equalizerBands = bands, equalizerPreset = -1)
    }

    fun setSkipSilence(enabled: Boolean) = updateAudio { it.copy(skipSilence = enabled) }

    fun setSpeed(speed: Float) = updateAudio { it.copy(speed = speed) }

    fun setPitch(pitch: Float) = updateAudio { it.copy(pitch = pitch) }

    fun setCrossfadeSeconds(seconds: Int) = updateAudio { it.copy(crossfadeSeconds = seconds) }

    fun setSwipeTowardEnd(action: RowSwipeAction) = updateSwipe { it.copy(towardEnd = action) }

    fun setSwipeTowardStart(action: RowSwipeAction) = updateSwipe { it.copy(towardStart = action) }

    private fun updateSwipe(block: (RowSwipeSettings) -> RowSwipeSettings) {
        viewModelScope.launch {
            swipeGate.withLock {
                settings.setRowSwipe(block(settings.rowSwipe.first()))
            }
        }
    }

    fun setMinDuration(duration: MinTrackDuration) = updateScan { it.copy(minDuration = duration) }

    fun rescan() {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            try {
                val report = rescanLibrary.rescan()
                found.tryEmit(report.kept)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                found.tryEmit(0)
            }
        }
    }

    fun cancelScan() {
        scanJob?.cancel()
    }

    fun setFolderInclusion(folder: String, inclusion: FolderInclusion) = updateScan { current ->
        applyFolderInclusion(current, folder, inclusion)
    }

    fun addIncludeFolder(folder: String) = updateScan { current ->
        current.copy(includeFolders = current.includeFolders + normalizeFolder(folder))
    }

    fun removeIncludeFolder(folder: String) = updateScan { current ->
        current.copy(includeFolders = current.includeFolders - normalizeFolder(folder))
    }

    fun addExcludeFolder(folder: String) = updateScan { current ->
        current.copy(excludeFolders = current.excludeFolders + normalizeFolder(folder))
    }

    fun removeExcludeFolder(folder: String) = updateScan { current ->
        current.copy(excludeFolders = current.excludeFolders - normalizeFolder(folder))
    }

    fun setPauseOnBecomingNoisy(enabled: Boolean) {
        viewModelScope.launch { settings.setPauseOnBecomingNoisy(enabled) }
    }

    fun setLyricsSource(source: LyricsSource) {
        viewModelScope.launch { settings.setLyricsSource(source) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { settings.clearSearchHistory() }
    }

    fun clearPlayHistory() {
        viewModelScope.launch { playStats?.clearHistory() }
    }

    private fun updateAudio(block: (AudioSettings) -> AudioSettings) {
        viewModelScope.launch {
            audioGate.withLock {
                settings.setAudioSettings(block(settings.audioSettings.first()))
            }
        }
    }

    private fun updateScan(block: (LibraryScanFilter) -> LibraryScanFilter) {
        viewModelScope.launch {
            scanGate.withLock {
                settings.setLibraryScan(block(settings.libraryScan.first()))
                scanner?.scan(SyncReason.UserRefresh)
            }
        }
    }
}

private data class Extras(
    val pauseOnNoisy: Boolean,
    val knownFolders: List<KnownFolder>,
    val telegramSavedCount: Int,
    val equalizer: EqualizerUi,
    val scanning: Boolean,
    val shizuku: ShizukuAvailability,
    val shizukuSongs: Int,
)

private data class ArtworkLook(
    val colors: Boolean,
    val blur: Float,
    val motion: ReduceMotionMode,
    val corner: Float,
    val glass: Float,
)

private data class Personalization(
    val style: NavaDesignStyle,
    val accent: Int?,
    val density: NavaDensity,
    val intensity: Float,
)

private data class Appearance(
    val mode: ThemeMode,
    val amoled: Boolean,
    val style: NavaDesignStyle,
    val accent: Int?,
    val density: NavaDensity,
    val animationIntensity: Float,
    val artworkColors: Boolean,
    val artworkBlur: Float,
    val cornerScale: Float,
    val glassIntensity: Float,
    val reduceMotion: ReduceMotionMode,
)
