// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.ThemePreset
import io.github.sirtypeofficial.nava.designsystem.ThemeSource
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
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
        assertEquals(ThemeMode.System, viewModel.state.value.themeMode)
        assertEquals(false, viewModel.state.value.amoled)
        assertEquals(ThemeSource.Preset(ThemePreset.Ink.id), viewModel.state.value.themeSource)
        assertEquals(false, viewModel.state.value.artworkColors)

        viewModel.setThemeMode(ThemeMode.Dark)
        viewModel.setAmoled(true)
        viewModel.setThemeSource(ThemeSource.Accent(0xFF6750A4.toInt()))
        viewModel.setArtworkColors(true)
        advanceUntilIdle()

        assertEquals(ThemeMode.Dark, viewModel.state.value.themeMode)
        assertEquals(true, viewModel.state.value.amoled)
        assertEquals(ThemeSource.Accent(0xFF6750A4.toInt()), viewModel.state.value.themeSource)
        assertEquals(true, viewModel.state.value.artworkColors)
        assertEquals(false, viewModel.state.value.hideDuplicates)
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
}
