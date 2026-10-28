// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContrastTest {
    @Test
    fun builtInThemesMeetWcagAa() {
        val schemes = builtInSchemes()
        assertEquals(ThemePreset.entries.size * 3 + 3, schemes.size)
        val failures = schemes.flatMap { (name, scheme) ->
            textAndIconPairs(scheme).mapNotNull { pair ->
                val ratio = contrastRatio(pair.foreground, pair.background)
                if (ratio + 0.001 < pair.minimum) {
                    "$name ${pair.label} $ratio < ${pair.minimum}"
                } else {
                    null
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    @Test
    fun navaDarkMeetsWcagAa() {
        val scheme = buildColorScheme(ThemeSource.Preset(ThemePreset.Nava.id), dark = true, amoled = false)
        val failures = textAndIconPairs(scheme).mapNotNull { pair ->
            val ratio = contrastRatio(pair.foreground, pair.background)
            if (ratio + 0.001 < pair.minimum) "${pair.label} $ratio" else null
        }
        assertEquals(Color(0xFF121212), scheme.background)
        assertEquals(Color(0xFF1DB954), scheme.primary)
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
        val light = buildColorScheme(ThemeSource.Preset(ThemePreset.Nava.id), dark = false, amoled = false)
        val lightFailures = textAndIconPairs(light).mapNotNull { pair ->
            val ratio = contrastRatio(pair.foreground, pair.background)
            if (ratio + 0.001 < pair.minimum) "light ${pair.label} $ratio" else null
        }
        assertTrue(lightFailures.isEmpty(), lightFailures.joinToString("\n"))
    }
}

private data class ContrastPair(
    val label: String,
    val foreground: Color,
    val background: Color,
    val minimum: Double,
)

private fun textAndIconPairs(scheme: ColorScheme): List<ContrastPair> = listOf(
    ContrastPair("onBackground/background", scheme.onBackground, scheme.background, 4.5),
    ContrastPair("onSurface/surface", scheme.onSurface, scheme.surface, 4.5),
    ContrastPair("onSurfaceVariant/surface", scheme.onSurfaceVariant, scheme.surface, 4.5),
    ContrastPair("onPrimary/primary", scheme.onPrimary, scheme.primary, 4.5),
    ContrastPair("primary/surface", scheme.primary, scheme.surface, 3.0),
    ContrastPair("onSecondaryContainer/secondaryContainer", scheme.onSecondaryContainer, scheme.secondaryContainer, 4.5),
    ContrastPair("onError/error", scheme.onError, scheme.error, 4.5),
    ContrastPair("error/surface", scheme.error, scheme.surface, 3.0),
    ContrastPair("onErrorContainer/errorContainer", scheme.onErrorContainer, scheme.errorContainer, 4.5),
)

