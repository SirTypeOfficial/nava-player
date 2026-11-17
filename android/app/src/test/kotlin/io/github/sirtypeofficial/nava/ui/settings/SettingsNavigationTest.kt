// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import io.github.sirtypeofficial.nava.ui.shell.routeOnBackStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsNavigationTest {
    @Test
    fun sourcesWithSettingsPopsToSettings() {
        assertEquals(
            SettingsBack.PopToSettings,
            settingsBackAction(listOf("home", SETTINGS_ROUTE, "settings/sources"), "settings/sources"),
        )
    }

    @Test
    fun sourcesWithoutSettingsPopsOnlyTheCurrentScreen() {
        assertEquals(
            SettingsBack.PopCurrent,
            settingsBackAction(listOf("home", "settings/sources"), "settings/sources"),
        )
    }

    @Test
    fun playbackPopsOneScreenWhenSettingsIsPresent() {
        assertEquals(
            SettingsBack.PopCurrent,
            settingsBackAction(listOf("home", SETTINGS_ROUTE, "settings/playback"), "settings/playback"),
        )
    }

    @Test
    fun gearReturnsToSettingsOnlyWhenThatScreenIsOnTheStack() {
        val underSettings = listOf("home", SETTINGS_ROUTE, "settings/sources")
        val sourcesOnly = listOf("home", "settings/sources")
        assertTrue(shouldReturnToSettingsRoot(underSettings, "settings/sources"))
        assertFalse(shouldReturnToSettingsRoot(sourcesOnly, "settings/sources"))
        assertFalse(shouldReturnToSettingsRoot(listOf("home", SETTINGS_ROUTE), SETTINGS_ROUTE))
        assertFalse(routeOnBackStack(sourcesOnly, SETTINGS_ROUTE))
    }
}
