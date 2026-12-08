// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ThemeResolverTest {
    @Test
    fun defaultsAreDarkImmersiveWithoutBlack() {
        val resolved = resolveTheme(
            settings = ThemeSettings(),
            dynamicColorAvailable = false,
            systemInDarkTheme = false,
        )
        assertTrue(resolved.dark)
        assertFalse(resolved.amoled)
        assertEquals(NavaDesignStyle.ImmersiveAudio, resolved.style)
        assertNull(resolved.accent)
        assertFalse(resolved.useDynamic)
        assertEquals(NavaCornerScale.DEFAULT, ThemeSettings().cornerScale)
        assertEquals(NavaGlassIntensity.DEFAULT, ThemeSettings().glassIntensity)
        assertEquals(NavaDensity.Comfortable, ThemeSettings().density)
        assertEquals(NavaAnimationIntensity.DEFAULT, ThemeSettings().animationIntensity)
    }

    @Test
    fun modeFollowsSystemUnlessLightDarkOrAmoled() {
        val systemLight = resolveTheme(ThemeSettings(mode = ThemeMode.System), false, systemInDarkTheme = false)
        assertFalse(systemLight.dark)
        assertFalse(systemLight.amoled)

        val systemDarkBlack = resolveTheme(
            ThemeSettings(mode = ThemeMode.System, amoled = true),
            dynamicColorAvailable = false,
            systemInDarkTheme = true,
        )
        assertTrue(systemDarkBlack.dark)
        assertTrue(systemDarkBlack.amoled)

        val systemLightKeepsFlagOffScreen = resolveTheme(
            ThemeSettings(mode = ThemeMode.System, amoled = true),
            dynamicColorAvailable = false,
            systemInDarkTheme = false,
        )
        assertFalse(systemLightKeepsFlagOffScreen.dark)
        assertFalse(systemLightKeepsFlagOffScreen.amoled)

        val light = resolveTheme(
            ThemeSettings(mode = ThemeMode.Light, amoled = true),
            dynamicColorAvailable = true,
            systemInDarkTheme = true,
        )
        assertFalse(light.dark)
        assertFalse(light.amoled)

        val amoled = resolveTheme(
            ThemeSettings(mode = ThemeMode.Amoled),
            dynamicColorAvailable = false,
            systemInDarkTheme = false,
        )
        assertTrue(amoled.dark)
        assertTrue(amoled.amoled)
    }

    @Test
    fun material3UsesWallpaperOnlyWhenAvailable() {
        val missing = resolveTheme(
            ThemeSettings(style = NavaDesignStyle.Material3),
            dynamicColorAvailable = false,
            systemInDarkTheme = true,
        )
        assertEquals(NavaDesignStyle.Material3, missing.style)
        assertFalse(missing.useDynamic)

        val ready = resolveTheme(
            ThemeSettings(style = NavaDesignStyle.Material3),
            dynamicColorAvailable = true,
            systemInDarkTheme = true,
        )
        assertTrue(ready.useDynamic)

        val other = resolveTheme(
            ThemeSettings(style = NavaDesignStyle.LiquidGlass),
            dynamicColorAvailable = true,
            systemInDarkTheme = true,
        )
        assertFalse(other.useDynamic)
        assertEquals(NavaDesignStyle.ImmersiveAudio, NavaDesignStyle.fromId("missing"))
        assertEquals(NavaDesignStyle.Fluent2, NavaDesignStyle.fromId("fluent2"))
    }

    @Test
    fun legacyDarkBlackShowsAsAmoled() {
        assertEquals(ThemeMode.Amoled, displayedThemeMode(ThemeMode.Dark, amoled = true))
        assertEquals(ThemeMode.Dark, displayedThemeMode(ThemeMode.Dark, amoled = false))
        assertEquals(ThemeMode.Amoled, displayedThemeMode(ThemeMode.Amoled, amoled = false))
        assertEquals(ThemeMode.System, displayedThemeMode(ThemeMode.System, amoled = true))
        assertEquals(ThemeMode.Light, displayedThemeMode(ThemeMode.Light, amoled = false))
    }

    @Test
    fun cornerStepsMatchTheScale() {
        assertEquals(NavaCornerScale.COMPACT, CornerRadiusStep.Compact.toScale())
        assertEquals(NavaCornerScale.DEFAULT, CornerRadiusStep.Default.toScale())
        assertEquals(NavaCornerScale.ROUNDED, CornerRadiusStep.Rounded.toScale())
        assertEquals(CornerRadiusStep.Compact, cornerRadiusStepOf(0.5f))
        assertEquals(CornerRadiusStep.Default, cornerRadiusStepOf(1f))
        assertEquals(CornerRadiusStep.Rounded, cornerRadiusStepOf(1.5f))
        assertEquals(CornerRadiusStep.Rounded, cornerRadiusStepOf(9f))
    }

    @Test
    fun widgetPaletteUsesSchemeAndCorner() {
        val dark = buildColorScheme(NavaDesignStyle.ImmersiveAudio, dark = true, amoled = false)
        val palette = widgetPalette(dark, NavaCornerScale.DEFAULT)
        assertEquals(0xFF1C1E23.toInt(), palette.surface)
        assertEquals(0xFF20C978.toInt(), palette.primary)
        assertEquals(16f, palette.cornerDp)

        val black = buildColorScheme(NavaDesignStyle.ImmersiveAudio, dark = true, amoled = true)
        val amoled = widgetPalette(black, NavaCornerScale.ROUNDED)
        assertEquals(0xFF000000.toInt(), amoled.surface)
        assertEquals(0xFF20C978.toInt(), amoled.primary)
        assertEquals(24f, amoled.cornerDp)
    }
}
