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
        assertEquals(NavaDesignStyle.entries.size * 3, schemes.size)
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
    fun immersiveDarkAndLightMeetWcagAa() {
        val scheme = buildColorScheme(NavaDesignStyle.ImmersiveAudio, dark = true, amoled = false)
        val failures = textAndIconPairs(scheme).mapNotNull { pair ->
            val ratio = contrastRatio(pair.foreground, pair.background)
            if (ratio + 0.001 < pair.minimum) "${pair.label} $ratio" else null
        }
        assertEquals(NavaPalette.background, scheme.background)
        assertEquals(NavaPalette.primary, scheme.primary)
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
        val light = buildColorScheme(NavaDesignStyle.ImmersiveAudio, dark = false, amoled = false)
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
            NavaPalette.primary,
            Color(0xFFFFFFFF),
            Color(0xFF000000),
            Color(0xFF808080),
            Color(0xFF90CAF9),
            Color(0xFF4A148C),
        )
        val themes = listOf(
            NavaPalette.surface to NavaPalette.textPrimary,
            NavaPalette.lightSurface to NavaPalette.lightText,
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
        val plain = headerContrast(null, NavaPalette.elevated, NavaPalette.textPrimary)
        assertEquals(NavaPalette.elevated, plain.top)
        assertTrue(contrastRatio(plain.onTop, plain.top) + 0.001 >= 4.5)
        val kept = headerContrast(Color(0xFFFFEB3B), NavaPalette.lightSurface, NavaPalette.lightText)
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
    ContrastPair("onSurface/elevated", scheme.onSurface, scheme.surfaceContainerHigh, 4.5),
    ContrastPair("onSurfaceVariant/surface", scheme.onSurfaceVariant, scheme.surface, 4.5),
    ContrastPair("onSurfaceVariant/elevated", scheme.onSurfaceVariant, scheme.surfaceContainerHigh, 4.5),
    ContrastPair("onPrimary/primary", scheme.onPrimary, scheme.primary, 4.5),
    ContrastPair("onSecondary/secondary", scheme.onSecondary, scheme.secondary, 4.5),
    ContrastPair("onTertiary/tertiary", scheme.onTertiary, scheme.tertiary, 4.5),
    ContrastPair("onError/error", scheme.onError, scheme.error, 4.5),
    ContrastPair("onErrorContainer/errorContainer", scheme.onErrorContainer, scheme.errorContainer, 4.5),
    ContrastPair("onPrimaryContainer/primaryContainer", scheme.onPrimaryContainer, scheme.primaryContainer, 4.5),
)
