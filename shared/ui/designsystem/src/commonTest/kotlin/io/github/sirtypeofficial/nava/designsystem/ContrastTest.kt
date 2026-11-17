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
        assertEquals(ThemePreset.entries.size * 3 + ThemeAccentSwatches.size * 3, schemes.size)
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

    @Test
    fun artworkHeaderPairsMeetAa() {
        val samples = listOf(
            Color(0xFFFFEB3B),
            Color(0xFFE53935),
            Color(0xFF1DB954),
            Color(0xFFFFFFFF),
            Color(0xFF000000),
            Color(0xFF808080),
            Color(0xFF90CAF9),
            Color(0xFF4A148C),
        )
        val themes = listOf(
            Color(0xFF121212) to Color(0xFFF2F2F2),
            Color(0xFFF6F6F6) to Color(0xFF121212),
        )
        val failures = samples.flatMap { accent ->
            themes.mapNotNull { (surface, onSurface) ->
                val pair = headerContrast(accent, surface, onSurface)
                val onTop = contrastRatio(pair.onTop, pair.top)
                val onEnd = contrastRatio(pair.onTop, surface)
                when {
                    onTop + 0.001 < 4.5 -> "top $accent on ${pair.top} = $onTop"
                    onEnd + 0.001 < 4.5 -> "surface $accent on $surface = $onEnd"
                    else -> null
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
        val plain = headerContrast(null, Color(0xFF121212), Color(0xFFF2F2F2))
        assertEquals(Color(0xFF121212), plain.top)
        assertTrue(contrastRatio(plain.onTop, plain.top) + 0.001 >= 4.5)
        val kept = headerContrast(Color(0xFFFFEB3B), Color(0xFFF6F6F6), Color(0xFF121212))
        assertTrue(kept.top.red > 0.9f && kept.top.green > 0.8f)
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

