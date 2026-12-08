// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ColorSchemeTest {
    @Test
    fun amoledDarkUsesPureBlackSurfacesAndElevatedTone() {
        val scheme = buildColorScheme(NavaDesignStyle.ImmersiveAudio, dark = true, amoled = true)
        assertEquals(Color.Black, scheme.background)
        assertEquals(Color.Black, scheme.surface)
        assertEquals(Color.Black, scheme.surfaceContainerLowest)
        assertEquals(Color.Black, scheme.surfaceContainerLow)
        assertEquals(NavaPalette.pureBlackElevated, scheme.surfaceContainerHigh)
        assertEquals(NavaPalette.textPrimary, scheme.onSurface)
        val plain = buildColorScheme(NavaDesignStyle.ImmersiveAudio, dark = true, amoled = false)
        assertNotEquals(Color.Black, plain.background)
        assertEquals(plain.primary, scheme.primary)
    }

    @Test
    fun lightIgnoresAmoled() {
        val plain = buildColorScheme(NavaDesignStyle.Fluent2, dark = false, amoled = false)
        val amoled = buildColorScheme(NavaDesignStyle.Fluent2, dark = false, amoled = true)
        assertEquals(plain.background, amoled.background)
        assertEquals(plain.surface, amoled.surface)
        assertEquals(plain.surfaceContainer, amoled.surfaceContainer)
        assertNotEquals(Color.Black, amoled.background)
    }

    @Test
    fun immersiveDarkUsesOwnerLayers() {
        val scheme = buildColorScheme(NavaDesignStyle.ImmersiveAudio, dark = true, amoled = false)
        assertEquals(NavaPalette.background, scheme.background)
        assertEquals(NavaPalette.surface, scheme.surface)
        assertEquals(NavaPalette.elevated, scheme.surfaceContainerHigh)
        assertEquals(NavaPalette.primary, scheme.primary)
        assertEquals(NavaPalette.secondary, scheme.secondary)
        assertEquals(NavaPalette.accent, scheme.tertiary)
        assertEquals(NavaPalette.onPrimary, scheme.onPrimary)
        val light = buildColorScheme(NavaDesignStyle.ImmersiveAudio, dark = false, amoled = false)
        assertEquals(NavaPalette.primary, light.primary)
        assertEquals(NavaPalette.lightBackground, light.background)
        assertEquals(NavaPalette.onPrimary, light.onPrimary)
    }
}
