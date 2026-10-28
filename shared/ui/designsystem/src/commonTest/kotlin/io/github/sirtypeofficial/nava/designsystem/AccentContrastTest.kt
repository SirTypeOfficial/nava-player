// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AccentContrastTest {
    @Test
    fun unreadableAccentFallsBack() {
        val fallback = Color(0xFF1DB954)
        val muddy = Color(0xFF0B3D1E)
        assertEquals(fallback, readableAccent(muddy, Color(0xFF121212), fallback))
        assertEquals(fallback, readableAccent(Color.Yellow, Color.White, fallback))
    }

    @Test
    fun readableAccentIsKept() {
        val green = Color(0xFF1DB954)
        assertEquals(green, readableAccent(green, Color(0xFF121212), Color.White))
    }

    @Test
    fun lerpColorClampsToTheEndpoints() {
        assertEquals(Color.Black, lerpColor(Color.Black, Color.White, 0f))
        assertEquals(Color.White, lerpColor(Color.Black, Color.White, 1f))
        assertEquals(Color.White, lerpColor(Color.Black, Color.White, 2f))
        val mid = lerpColor(Color.Black, Color.White, 0.5f)
        assertEquals(0.5f, mid.red, 0.01f)
    }

    @Test
    fun tintBacksOffUntilTextStaysReadable() {
        val text = Color(0xFFF2F2F2)
        val tinted = tintKeepingContrast(Color(0xFF121212), Color.White, text, maxAmount = 1f)
        assertTrue(contrastRatio(text, tinted) + 0.001 >= 4.5)
        assertTrue(tinted.red < 0.5f)
    }
}
