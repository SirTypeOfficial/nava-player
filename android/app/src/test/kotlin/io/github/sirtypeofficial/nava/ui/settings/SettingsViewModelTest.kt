// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import io.github.sirtypeofficial.nava.designsystem.NavaAnimationIntensity
import io.github.sirtypeofficial.nava.designsystem.NavaCornerScale
import io.github.sirtypeofficial.nava.designsystem.NavaDensity
import io.github.sirtypeofficial.nava.designsystem.NavaDesignStyle
import io.github.sirtypeofficial.nava.designsystem.NavaGlassIntensity
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.library.PlayStatsRepository
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.settings.MinTrackDuration
import io.github.sirtypeofficial.nava.settings.ReduceMotionMode
import io.github.sirtypeofficial.nava.settings.ReplayGainMode
import io.github.sirtypeofficial.nava.settings.RowSwipeAction
import io.github.sirtypeofficial.nava.settings.RowSwipeSettings
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakeScanner
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.runVmTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsViewModelTest {
    @Test
    fun `theme setters update state`() = runVmTest {
        val settings = FakeSettings()
        val viewModel = SettingsViewModel(settings, FakeLibraryRepository())
        val collector = launch { viewModel.state.collect {} }
        advanceUntilIdle()
        assertEquals(ThemeMode.Dark, viewModel.state.value.themeMode)
        assertEquals(false, viewModel.state.value.amoled)
        assertEquals(NavaDesignStyle.ImmersiveAudio, viewModel.state.value.style)
        assertEquals(null, viewModel.state.value.accent)
        assertEquals(NavaDensity.Comfortable, viewModel.state.value.density)
        assertEquals(NavaAnimationIntensity.DEFAULT, viewModel.state.value.animationIntensity)
        assertEquals(true, viewModel.state.value.artworkColors)
        assertEquals(0.6f, viewModel.state.value.artworkBlur, 0.001f)
        assertEquals(NavaCornerScale.DEFAULT, viewModel.state.value.cornerScale)
        assertEquals(NavaGlassIntensity.DEFAULT, viewModel.state.value.glassIntensity)
        assertEquals(ReduceMotionMode.FollowSystem, viewModel.state.value.reduceMotion)

        viewModel.setAmoled(true)
        advanceUntilIdle()
        assertEquals(true, viewModel.state.value.amoled)

        viewModel.setDisplayedThemeMode(ThemeMode.Amoled)
        viewModel.setDesignStyle(NavaDesignStyle.Aurora)
        viewModel.setAccentOverride(0xFF6750A4.toInt())
        viewModel.setDensity(NavaDensity.Compact)
        viewModel.setAnimationIntensity(NavaAnimationIntensity.OFF)
        viewModel.setArtworkColors(false)
        viewModel.setArtworkBlur(0.25f)
        viewModel.setCornerScale(NavaCornerScale.COMPACT)
        viewModel.setGlassIntensity(0.2f)
        viewModel.setReduceMotion(ReduceMotionMode.Off)
        advanceUntilIdle()

        assertEquals(ThemeMode.Amoled, viewModel.state.value.themeMode)
        assertEquals(true, viewModel.state.value.amoled)
        assertEquals(NavaDesignStyle.Aurora, viewModel.state.value.style)
        assertEquals(0xFF6750A4.toInt(), viewModel.state.value.accent)
        assertEquals(NavaDensity.Compact, viewModel.state.value.density)
        assertEquals(NavaAnimationIntensity.OFF, viewModel.state.value.animationIntensity)
        assertEquals(false, viewModel.state.value.artworkColors)
        assertEquals(0.25f, viewModel.state.value.artworkBlur, 0.001f)
        assertEquals(NavaCornerScale.COMPACT, viewModel.state.value.cornerScale)
        assertEquals(0.2f, viewModel.state.value.glassIntensity)
        assertEquals(ReduceMotionMode.Off, viewModel.state.value.reduceMotion)
        viewModel.setArtworkColors(true)
        advanceUntilIdle()
        assertEquals(true, viewModel.state.value.artworkColors)
        assertEquals(true, viewModel.state.value.hideDuplicates)
        collector.cancel()
        advanceUntilIdle()
    }

    @Test
    fun `crash reports toggle updates state`() = runVmTest {
        val settings = FakeSettings()
        val hidden = SettingsViewModel(settings, FakeLibraryRepository())
        val hiddenCollector = launch { hidden.state.collect {} }
        advanceUntilIdle()
        assertEquals(false, hidden.state.value.crashReportsAvailable)
        assertEquals(false, hidden.state.value.crashReportsEnabled)
        hiddenCollector.cancel()
        advanceUntilIdle()

        val viewModel = SettingsViewModel(
            settings,
            FakeLibraryRepository(),
            crashReportsAvailable = true,
        )
        val collector = launch { viewModel.state.collect {} }
        advanceUntilIdle()
        assertEquals(true, viewModel.state.value.crashReportsAvailable)
        assertEquals(false, viewModel.state.value.crashReportsEnabled)

        viewModel.setCrashReportsEnabled(true)
        advanceUntilIdle()
        assertEquals(true, viewModel.state.value.crashReportsEnabled)

        viewModel.setCrashReportsEnabled(false)
        advanceUntilIdle()
        assertEquals(false, viewModel.state.value.crashReportsEnabled)
        collector.cancel()
        advanceUntilIdle()
    }

    @Test
    fun `next up rule updates state`() = runVmTest {
        val settings = FakeSettings()
        val viewModel = SettingsViewModel(settings, FakeLibraryRepository())
        val collector = launch { viewModel.state.collect {} }
        advanceUntilIdle()
        assertEquals(NextUpRule.SameContext, viewModel.state.value.nextUpRule)
        viewModel.setNextUpRule(NextUpRule.FileNameOrder)
        advanceUntilIdle()
        assertEquals(NextUpRule.FileNameOrder, viewModel.state.value.nextUpRule)
        collector.cancel()
        advanceUntilIdle()
    }

    @Test
    fun `speed replay gain and library scan update state`() = runVmTest {
        val settings = FakeSettings()
        val scanner = FakeScanner()
        val stats = RecordingPlayStats()
        val viewModel = SettingsViewModel(
            settings = settings,
            repository = FakeLibraryRepository(),
            scanner = scanner,
            playStats = stats,
        )
        val collector = launch { viewModel.state.collect {} }
        advanceUntilIdle()
        assertEquals(ReplayGainMode.Off, viewModel.state.value.audio.replayGain)
        assertEquals(1f, viewModel.state.value.audio.speed, 0.001f)
        assertEquals(MinTrackDuration.Sec30, viewModel.state.value.libraryScan.minDuration)
        assertEquals(false, viewModel.state.value.crashReportsAvailable)

        viewModel.setReplayGain(ReplayGainMode.Track)
        viewModel.setSpeed(1.5f)
        viewModel.setCrossfadeSeconds(14)
        viewModel.setMinDuration(MinTrackDuration.Sec10)
        viewModel.clearPlayHistory()
        advanceUntilIdle()

        assertEquals(ReplayGainMode.Track, viewModel.state.value.audio.replayGain)
        assertEquals(1.5f, viewModel.state.value.audio.speed, 0.001f)
        assertEquals(12, viewModel.state.value.audio.crossfadeSeconds)
        assertEquals(MinTrackDuration.Sec10, viewModel.state.value.libraryScan.minDuration)
        assertEquals(listOf(SyncReason.UserRefresh), scanner.reasons)
        assertEquals(true, stats.cleared)
        collector.cancel()
        advanceUntilIdle()
    }

    @Test
    fun `folder inclusion replaces the other list and rescans`() = runVmTest {
        val settings = FakeSettings()
        val scanner = FakeScanner()
        val viewModel = SettingsViewModel(
            settings = settings,
            repository = FakeLibraryRepository(),
            scanner = scanner,
        )
        val collector = launch { viewModel.state.collect {} }
        advanceUntilIdle()
        viewModel.setFolderInclusion("Music/Live", FolderInclusion.Included)
        advanceUntilIdle()
        assertEquals(setOf("Music/Live"), viewModel.state.value.libraryScan.includeFolders)
        assertEquals(false, viewModel.state.value.scanning)

        viewModel.setFolderInclusion("Music/Live", FolderInclusion.Excluded)
        advanceUntilIdle()
        assertEquals(emptySet<String>(), viewModel.state.value.libraryScan.includeFolders)
        assertEquals(setOf("Music/Live"), viewModel.state.value.libraryScan.excludeFolders)
        assertEquals(listOf(SyncReason.UserRefresh, SyncReason.UserRefresh), scanner.reasons)
        collector.cancel()
        advanceUntilIdle()
    }

    @Test
    fun `swipe actions round trip`() = runVmTest {
        val settings = FakeSettings()
        val viewModel = SettingsViewModel(settings, FakeLibraryRepository())
        val collector = launch { viewModel.state.collect {} }
        advanceUntilIdle()
        assertEquals(RowSwipeSettings(), viewModel.state.value.rowSwipe)
        viewModel.setSwipeTowardEnd(RowSwipeAction.PlayNext)
        viewModel.setSwipeTowardStart(RowSwipeAction.Hide)
        advanceUntilIdle()
        assertEquals(
            RowSwipeSettings(towardEnd = RowSwipeAction.PlayNext, towardStart = RowSwipeAction.Hide),
            viewModel.state.value.rowSwipe,
        )
        collector.cancel()
        advanceUntilIdle()
    }
}

private class RecordingPlayStats : PlayStatsRepository {
    var cleared = false
    override suspend fun recordPlay(clusterKey: String, at: Long) = Unit
    override suspend fun clearHistory() {
        cleared = true
    }
}
