// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ColorSchemeTest {
    @Test
    fun amoledDarkUsesPureBlackSurfaces() {
        val scheme = buildColorScheme(ThemeSource.Preset(ThemePreset.Ink.id), dark = true, amoled = true)
        assertEquals(Color.Black, scheme.background)
        assertEquals(Color.Black, scheme.surface)
        assertEquals(Color.Black, scheme.surfaceContainerLowest)
        assertEquals(Color.Black, scheme.surfaceContainerLow)
        assertEquals(Color.Black, scheme.surfaceContainer)
        assertEquals(Color.Black, scheme.surfaceContainerHigh)
        assertEquals(Color.Black, scheme.surfaceContainerHighest)
        val plain = buildColorScheme(ThemeSource.Preset(ThemePreset.Ink.id), dark = true, amoled = false)
        assertNotEquals(Color.Black, plain.background)
        assertEquals(plain.primary, scheme.primary)
    }

    @Test
    fun lightIgnoresAmoled() {
        val plain = buildColorScheme(ThemeSource.Preset(ThemePreset.Ink.id), dark = false, amoled = false)
        val amoled = buildColorScheme(ThemeSource.Preset(ThemePreset.Ink.id), dark = false, amoled = true)
        assertEquals(plain.background, amoled.background)
        assertEquals(plain.surface, amoled.surface)
        assertEquals(plain.surfaceContainer, amoled.surfaceContainer)
        assertNotEquals(Color.Black, amoled.background)
    }

    @Test
    fun presetsHaveDistinctPrimaries() {
        val light = ThemePreset.entries.map {
            buildColorScheme(ThemeSource.Preset(it.id), dark = false, amoled = false).primary
        }
        val dark = ThemePreset.entries.map {
            buildColorScheme(ThemeSource.Preset(it.id), dark = true, amoled = false).primary
        }
        assertEquals(ThemePreset.entries.size, light.toSet().size)
        assertEquals(ThemePreset.entries.size, dark.toSet().size)
    }

    @Test
    fun accentLightPrimaryIsTheAccent() {
        val argb = 0xFF6750A4.toInt()
        val scheme = buildColorScheme(ThemeSource.Accent(argb), dark = false, amoled = true)
        assertEquals(Color(0xFF6750A4), scheme.primary)
        assertNotEquals(Color.Black, scheme.background)
    }

    @Test
    fun dynamicAmoledKeepsPrimaryAndBlacksSurfaces() {
        val dynamic = darkColorScheme(
            primary = Color(0xFFABCDEF),
            background = Color(0xFF222222),
            surface = Color(0xFF222222),
        )
        val scheme = buildColorScheme(ThemeSource.Dynamic, dark = true, amoled = true, dynamic = dynamic)
        assertEquals(Color(0xFFABCDEF), scheme.primary)
        assertEquals(Color.Black, scheme.background)
        assertEquals(Color.Black, scheme.surfaceContainer)
        val missing = buildColorScheme(ThemeSource.Dynamic, dark = false, amoled = false, dynamic = null)
        val nava = buildColorScheme(ThemeSource.Preset(ThemePreset.Nava.id), dark = false, amoled = false)
        assertEquals(nava.primary, missing.primary)
    }

    @Test
    fun navaDarkUsesNearBlackLayers() {
        val scheme = buildColorScheme(ThemeSource.Preset(ThemePreset.Nava.id), dark = true, amoled = false)
        assertEquals(Color(0xFF121212), scheme.background)
        assertEquals(Color(0xFF121212), scheme.surface)
        assertEquals(Color(0xFF1E1E1E), scheme.surfaceContainerLow)
        assertEquals(Color(0xFF2A2A2A), scheme.surfaceContainerHigh)
        assertEquals(Color(0xFF1DB954), scheme.primary)
        assertEquals(scheme.primary, scheme.secondaryContainer)
        assertEquals(scheme.onPrimary, scheme.onSecondaryContainer)
        assertEquals(scheme.primary, scheme.tertiary)
        val amoled = buildColorScheme(ThemeSource.Preset(ThemePreset.Nava.id), dark = true, amoled = true)
        assertEquals(Color.Black, amoled.background)
        assertEquals(Color.Black, amoled.surfaceContainerHigh)
        assertEquals(scheme.primary, amoled.primary)
        val light = buildColorScheme(ThemeSource.Preset(ThemePreset.Nava.id), dark = false, amoled = false)
        assertEquals(Color(0xFF0B6E3A), light.primary)
        assertNotEquals(Color(0xFF121212), light.background)
    }
}
