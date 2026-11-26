// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavaTokenTest {
    @Test
    fun everyStyleResolvesAFullTokenSet() {
        val failures = NavaDesignStyle.entries.flatMap { style ->
            listOf(false, true).flatMap { dark ->
                val tokens = resolveNavaTokens(ThemeSettings(style = style), dark = dark)
                missing(style, dark, tokens)
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    @Test
    fun textOnBackgroundAndSurfaceMeetsAaInEveryStyle() {
        val failures = NavaDesignStyle.entries.flatMap { style ->
            listOf(
                "light" to resolveNavaTokens(ThemeSettings(style = style), dark = false),
                "dark" to resolveNavaTokens(ThemeSettings(style = style), dark = true),
                "amoled" to resolveNavaTokens(
                    ThemeSettings(style = style, mode = ThemeMode.Amoled, amoled = true),
                    dark = true,
                ),
            ).flatMap { (mode, tokens) ->
                contrastFailures("$mode ${style.id}", tokens.colors)
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    @Test
    fun immersiveDarkUsesTheOwnerPalette() {
        val colors = resolveNavaTokens(ThemeSettings(), dark = true).colors
        assertEquals(NavaDesignStyle.ImmersiveAudio, ThemeSettings().style)
        assertEquals(NavaPalette.background, colors.background)
        assertEquals(NavaPalette.surface, colors.surface)
        assertEquals(NavaPalette.elevated, colors.elevated)
        assertEquals(NavaPalette.primary, colors.primary)
        assertEquals(NavaPalette.onPrimary, colors.onPrimary)
        assertEquals(NavaPalette.secondary, colors.secondary)
        assertEquals(NavaPalette.accent, colors.accent)
        assertEquals(NavaPalette.textPrimary, colors.textPrimary)
        assertEquals(NavaPalette.textSecondary, colors.textSecondary)
        assertEquals(NavaPalette.divider, colors.divider)
    }

    @Test
    fun pureBlackKeepsElevatedAndTextPrimary() {
        val colors = resolveNavaTokens(
            ThemeSettings(mode = ThemeMode.Amoled, amoled = true),
            dark = true,
        ).colors
        assertEquals(Color.Black, colors.background)
        assertEquals(Color.Black, colors.surface)
        assertEquals(NavaPalette.pureBlackElevated, colors.elevated)
        assertEquals(NavaPalette.textPrimary, colors.textPrimary)
        assertEquals(NavaPalette.primary, colors.primary)
    }

    @Test
    fun lightIgnoresPureBlack() {
        val plain = resolveNavaTokens(ThemeSettings(mode = ThemeMode.Light), dark = false)
        val black = resolveNavaTokens(
            ThemeSettings(mode = ThemeMode.Light, amoled = true),
            dark = false,
        )
        assertEquals(plain.colors.background, black.colors.background)
        assertEquals(NavaPalette.lightBackground, plain.colors.background)
        assertEquals(NavaPalette.lightPrimaryText, plain.colors.primaryText)
    }

    @Test
    fun accentOverridePicksAReadableOnColorOrKeepsGreen() {
        val kept = buildColorScheme(
            NavaDesignStyle.ImmersiveAudio,
            dark = true,
            amoled = false,
            accent = 0xFF777777.toInt(),
        )
        assertEquals(NavaPalette.primary, kept.primary)
        assertEquals(NavaPalette.onPrimary, kept.onPrimary)

        val applied = buildColorScheme(
            NavaDesignStyle.ImmersiveAudio,
            dark = true,
            amoled = false,
            accent = 0xFF38BDF8.toInt(),
        )
        assertEquals(Color(0xFF38BDF8), applied.primary)
        assertEquals(NavaPalette.onPrimary, applied.onPrimary)
        assertTrue(contrastRatio(applied.onPrimary, applied.primary) + 0.001 >= 4.5)
        assertEquals(NavaPalette.background, applied.background)
    }

    @Test
    fun reduceMotionAndZeroIntensityHaveNoDuration() {
        val reduced = navaMotion(intensity = NavaAnimationIntensity.EXPRESSIVE, reduceMotion = true)
        assertEquals(0, reduced.durationMs(reduced.longMs))
        assertEquals(0, reduced.durationMs(10_000))
        assertFalse(reduced.springActive())
        val off = navaMotion(intensity = NavaAnimationIntensity.OFF, reduceMotion = false)
        assertEquals(0, off.durationMs(off.pressMs))
        assertEquals(0, off.durationMs(off.snackbarMs))
    }

    @Test
    fun intensityScalesTweensAndCapsTheLongToken() {
        val full = navaMotion(intensity = 1f)
        assertEquals(150, full.durationMs(full.pressMs))
        assertEquals(400, full.durationMs(full.longMs))
        val reduced = navaMotion(intensity = NavaAnimationIntensity.REDUCED)
        assertEquals(90, reduced.durationMs(reduced.pressMs))
        assertEquals(1f, reduced.sheetDamping)
        val expressive = navaMotion(intensity = NavaAnimationIntensity.EXPRESSIVE)
        assertEquals(500, expressive.durationMs(expressive.longMs))
        assertTrue(expressive.durationMs(expressive.longMs) <= 500)
    }

    @Test
    fun styleVariantsAndRetroBackground() {
        val retro = resolveNavaTokens(ThemeSettings(style = NavaDesignStyle.Retro), dark = true)
        assertEquals(NavaPalette.retroBackground, retro.colors.background)
        assertEquals(ButtonVariant.StrokeCircle, retro.variants.buttons)
        assertTrue(retro.variants.scanline)
        val still = resolveNavaTokens(
            ThemeSettings(style = NavaDesignStyle.Retro, reduceMotion = true),
            dark = true,
        )
        assertFalse(still.variants.scanline)
        val material = resolveNavaTokens(ThemeSettings(style = NavaDesignStyle.Material3), dark = true)
        assertEquals(NavIndicator.TonalPill, material.variants.navigation)
        val minimal = resolveNavaTokens(ThemeSettings(style = NavaDesignStyle.DarkMinimal), dark = true)
        assertEquals(HeaderVariant.Flat, minimal.variants.header)
        assertEquals(0.dp, minimal.shapes.large)
        assertEquals(NavaTokens.Radius.pill, minimal.shapes.pill)
        val bento = resolveNavaTokens(ThemeSettings(style = NavaDesignStyle.Bento), dark = true)
        assertEquals(HomeVariant.Bento, bento.variants.home)
        assertEquals(1.02f, bento.motion.pressScale)
        val aurora = resolveNavaTokens(ThemeSettings(style = NavaDesignStyle.Aurora), dark = true)
        assertEquals(10_000, aurora.variants.decorativeLoopMs)
        assertEquals(HeaderVariant.AuroraMesh, aurora.variants.header)
    }

    @Test
    fun homeRowDensityScalesAndKeepsTheTouchFloor() {
        val comfortable = navaHomeMetrics(NavaDesignStyle.ImmersiveAudio, NavaDensity.Comfortable)
        assertEquals(48.dp, comfortable.rowArt)
        assertEquals(64.dp, comfortable.rowMin)
        assertEquals(200.dp, comfortable.trackRowWidth)
        assertEquals(320.dp, comfortable.pinnedRowWidth)
        assertEquals(112.dp, comfortable.card)
        assertEquals(160.dp, comfortable.wash)
        val compact = navaHomeMetrics(NavaDesignStyle.ImmersiveAudio, NavaDensity.Compact)
        assertEquals(40.dp, compact.rowArt)
        assertEquals(56.dp, compact.rowMin)
        assertTrue(compact.card < comfortable.card)
        assertTrue(compact.trackRowWidth < comfortable.trackRowWidth)
        val spacious = navaHomeMetrics(NavaDesignStyle.ImmersiveAudio, NavaDensity.Spacious)
        assertTrue(spacious.rowArt > comfortable.rowArt)
        assertTrue(spacious.rowMin > comfortable.rowMin)
        assertTrue(spacious.card > comfortable.card)
        val fluent = navaHomeMetrics(NavaDesignStyle.Fluent2, NavaDensity.Comfortable)
        assertEquals(compact.rowArt, fluent.rowArt)
        assertEquals(compact.rowMin, fluent.rowMin)
        for (style in NavaDesignStyle.entries) {
            for (density in NavaDensity.entries) {
                val metrics = navaHomeMetrics(style, density)
                assertTrue(metrics.rowMin >= 48.dp, "${style.id} ${density.id} ${metrics.rowMin}")
                assertTrue(metrics.rowArt >= 4.dp)
            }
        }
        val resolved = resolveNavaTokens(ThemeSettings(), dark = true)
        assertEquals(comfortable.rowArt, resolved.home.rowArt)
        assertEquals(comfortable.rowMin, resolved.home.rowMin)
    }

    @Test
    fun densityTableAndTouchFloor() {
        val comfortable = navaSpacing(NavaDesignStyle.ImmersiveAudio, NavaDensity.Comfortable)
        assertEquals(16.dp, comfortable.lg)
        assertEquals(24.dp, comfortable.xl)
        assertEquals(32.dp, comfortable.xxl)
        assertEquals(48.dp, comfortable.touch)
        val compact = navaSpacing(NavaDesignStyle.ImmersiveAudio, NavaDensity.Compact)
        assertEquals(12.dp, compact.lg)
        assertEquals(20.dp, compact.xl)
        assertEquals(28.dp, compact.xxl)
        assertEquals(48.dp, compact.touch)
        val spacious = navaSpacing(NavaDesignStyle.ImmersiveAudio, NavaDensity.Spacious)
        assertEquals(20.dp, spacious.lg)
        assertEquals(28.dp, spacious.xl)
        assertEquals(36.dp, spacious.xxl)
        val fluent = navaSpacing(NavaDesignStyle.Fluent2, NavaDensity.Comfortable)
        assertEquals(compact.lg, fluent.lg)
    }

    @Test
    fun liquidGlassDropsBlurBelowApi31() {
        val glass = navaGlass(1f, NavaDesignStyle.LiquidGlass)
        assertEquals(16.dp, glass.blur)
        assertEquals(0.15f, glass.scrimAlpha, 0.001f)
        val below = glassLayers(30, glass)
        assertEquals(GlassRender.Scrim, below.render)
        assertEquals(0.dp, below.blur)
        assertEquals(1f, below.scrimAlpha)
        val at31 = glassLayers(31, glass)
        assertEquals(GlassRender.Blur, at31.render)
        assertEquals(16.dp, at31.blur)
        assertEquals(0.15f, at31.scrimAlpha, 0.001f)
    }

    @Test
    fun albumArtHookUsesElevatedWithoutArtAndZeroBlurBelowApi31() {
        val missing = albumArtPalette(
            sampled = Color(0xFFFFEB3B),
            enabled = false,
            surface = NavaPalette.surface,
            elevated = NavaPalette.elevated,
            onSurface = NavaPalette.textPrimary,
            blurFraction = 0.6f,
            sdkInt = 34,
        )
        assertNull(missing.accent)
        assertEquals(NavaPalette.elevated, missing.headerTop)
        assertEquals(0f, missing.blurDp)
        val painted = albumArtPalette(
            sampled = Color(0xFFFFEB3B),
            enabled = true,
            surface = NavaPalette.surface,
            elevated = NavaPalette.elevated,
            onSurface = NavaPalette.textPrimary,
            blurFraction = 0.6f,
            sdkInt = 30,
        )
        assertNotNull(painted.accent)
        assertEquals(0f, painted.blurDp)
        assertTrue(contrastRatio(painted.headerOn, painted.headerTop) + 0.001 >= 4.5)
        assertEquals(pickAlbumArtAccent(1, 2, 3), 1)
        assertEquals(pickAlbumArtAccent(null, 2, 3), 2)
        assertNull(pickAlbumArtAccent(null, null, null))
    }

    @Test
    fun material3DynamicKeepsWallpaperPrimary() {
        val dynamic = buildColorScheme(
            NavaDesignStyle.ImmersiveAudio,
            dark = true,
            amoled = false,
        ).copy(primary = Color(0xFFABCDEF), onPrimary = NavaPalette.onPrimary)
        val scheme = buildColorScheme(
            NavaDesignStyle.Material3,
            dark = true,
            amoled = true,
            dynamic = dynamic,
        )
        assertEquals(Color(0xFFABCDEF), scheme.primary)
        assertEquals(Color.Black, scheme.background)
        assertEquals(NavaPalette.pureBlackElevated, scheme.surfaceContainerHigh)
        val missing = buildColorScheme(NavaDesignStyle.Material3, dark = true, amoled = false, dynamic = null)
        assertEquals(NavaPalette.primary, missing.primary)
    }
}

private fun missing(style: NavaDesignStyle, dark: Boolean, tokens: NavaTokenSet): List<String> {
    val prefix = "${style.id} dark=$dark"
    val gaps = mutableListOf<String>()
    if (tokens.style != style) gaps += "$prefix style"
    if (tokens.type.body.fontSize.value != 16f) gaps += "$prefix body"
    if (tokens.type.label.fontSize.value != 12f) gaps += "$prefix label"
    if (tokens.type.display.fontSize.value != 32f) gaps += "$prefix display"
    if (tokens.spacing.touch != 48.dp) gaps += "$prefix touch"
    if (tokens.shapes.pill != NavaTokens.Radius.pill) gaps += "$prefix pill"
    if (tokens.motion.pressMs != 150 || tokens.motion.longMs != 400) gaps += "$prefix motion"
    if (tokens.colors.textPrimary.alpha <= 0f || tokens.colors.background.alpha <= 0f) gaps += "$prefix color"
    if (tokens.glass.intensity.isNaN()) gaps += "$prefix glass"
    if (tokens.header.expanded != 168.dp || tokens.header.collapsed != 64.dp) gaps += "$prefix header"
    if (tokens.header.parallax != 16.dp || tokens.header.playVisual != 40.dp) gaps += "$prefix header-motion"
    if (tokens.home.rowMin < 48.dp || tokens.home.rowArt < 4.dp) gaps += "$prefix home"
    return gaps
}

private fun contrastFailures(name: String, colors: NavaColorTokens): List<String> {
    val pairs = listOf(
        "text/background" to (colors.textPrimary to colors.background),
        "text/surface" to (colors.textPrimary to colors.surface),
        "text/elevated" to (colors.textPrimary to colors.elevated),
        "muted/background" to (colors.textSecondary to colors.background),
        "muted/surface" to (colors.textSecondary to colors.surface),
        "muted/elevated" to (colors.textSecondary to colors.elevated),
        "onPrimary/primary" to (colors.onPrimary to colors.primary),
        "onSecondary/secondary" to (colors.onSecondary to colors.secondary),
        "onAccent/accent" to (colors.onAccent to colors.accent),
        "onError/error" to (colors.onError to colors.error),
        "primaryText/surface" to (colors.primaryText to colors.surface),
        "accentText/surface" to (colors.accentText to colors.surface),
        "onTelegram" to (colors.onSourceTelegram to colors.sourceTelegram),
        "onLocal" to (colors.onSourceLocal to colors.sourceLocal),
    )
    return pairs.mapNotNull { (label, pair) ->
        val ratio = contrastRatio(pair.first, pair.second)
        if (ratio + 0.001 < 4.5) "$name $label $ratio" else null
    }
}
