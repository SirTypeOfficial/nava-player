// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class NavaColorTokens(
    val background: Color,
    val surface: Color,
    val elevated: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val error: Color,
    val onError: Color,
    val primaryText: Color,
    val accentText: Color,
    val scrim: Color,
    val sourceTelegram: Color,
    val onSourceTelegram: Color,
    val sourceLocal: Color,
    val onSourceLocal: Color,
)

data class NavaTokenSet(
    val style: NavaDesignStyle,
    val colors: NavaColorTokens,
    val shapes: NavaShapes,
    val spacing: NavaSpacingScale,
    val type: NavaTypeTokens,
    val motion: NavaMotion,
    val variants: NavaVariants,
    val glass: NavaGlass,
    val header: NavaHeaderMetrics,
    val home: NavaHomeMetrics,
)

data class NavaTypeTokens(
    val display: androidx.compose.ui.text.TextStyle,
    val headline: androidx.compose.ui.text.TextStyle,
    val title: androidx.compose.ui.text.TextStyle,
    val titleCompact: androidx.compose.ui.text.TextStyle,
    val body: androidx.compose.ui.text.TextStyle,
    val bodyCompact: androidx.compose.ui.text.TextStyle,
    val label: androidx.compose.ui.text.TextStyle,
)

private val defaultType = NavaTypeTokens(
    display = NavaTypeScale.display,
    headline = NavaTypeScale.headline,
    title = NavaTypeScale.title,
    titleCompact = NavaTypeScale.titleCompact,
    body = NavaTypeScale.body,
    bodyCompact = NavaTypeScale.bodyCompact,
    label = NavaTypeScale.label,
)

/**
 * Full token set for one style after personalization.
 * Glass here is the recipe. [glassLayers] drops the blur below API 31.
 */
fun resolveNavaTokens(
    settings: ThemeSettings,
    dark: Boolean,
    dynamic: ColorScheme? = null,
): NavaTokenSet {
    val pureBlack = dark && (settings.amoled || settings.mode == ThemeMode.Amoled)
    val scheme = buildColorScheme(
        style = settings.style,
        dark = dark,
        amoled = pureBlack,
        accent = settings.accent,
        dynamic = if (settings.style == NavaDesignStyle.Material3) dynamic else null,
    )
    val colors = NavaColorTokens(
        background = scheme.background,
        surface = scheme.surface,
        elevated = scheme.surfaceContainerHigh,
        primary = scheme.primary,
        onPrimary = scheme.onPrimary,
        secondary = scheme.secondary,
        onSecondary = scheme.onSecondary,
        accent = scheme.tertiary,
        onAccent = scheme.onTertiary,
        textPrimary = scheme.onSurface,
        textSecondary = scheme.onSurfaceVariant,
        divider = scheme.outlineVariant,
        error = scheme.error,
        onError = scheme.onError,
        primaryText = readableAccent(
            scheme.primary,
            scheme.surface,
            if (dark) NavaPalette.primary else NavaPalette.lightPrimaryText,
        ),
        accentText = readableAccent(
            scheme.tertiary,
            scheme.surface,
            if (dark) NavaPalette.accent else NavaPalette.lightAccentText,
        ),
        scrim = scheme.scrim,
        sourceTelegram = NavaPalette.sourceTelegram,
        onSourceTelegram = NavaPalette.onSourceTelegram,
        sourceLocal = NavaPalette.sourceLocal,
        onSourceLocal = NavaPalette.onSourceLocal,
    )
    return NavaTokenSet(
        style = settings.style,
        colors = colors,
        shapes = navaShapes(settings.cornerScale, settings.style),
        spacing = navaSpacing(settings.style, settings.density),
        type = defaultType,
        motion = navaMotion(settings.style, settings.animationIntensity, settings.reduceMotion),
        variants = navaVariants(settings.style, settings.reduceMotion),
        glass = navaGlass(settings.glassIntensity, settings.style),
        header = navaHeaderMetrics(),
        home = navaHomeMetrics(settings.style, settings.density),
    )
}

val LocalNavaTokens = staticCompositionLocalOf {
    resolveNavaTokens(ThemeSettings(), dark = true)
}

/** Vibrant, then dominant, then muted. Null when the cover has no sample. */
fun pickAlbumArtAccent(vibrant: Int?, dominant: Int?, muted: Int?): Int? =
    vibrant ?: dominant ?: muted

data class AlbumArtPalette(
    val accent: Color?,
    val headerTop: Color,
    val headerOn: Color,
    val blurDp: Float,
)

/**
 * Header colors and blur for a cover.
 * No art, or colors turned off, uses [elevated]. Blur is 0 below API 31.
 */
fun albumArtPalette(
    sampled: Color?,
    enabled: Boolean,
    surface: Color,
    elevated: Color,
    onSurface: Color,
    blurFraction: Float,
    sdkInt: Int,
): AlbumArtPalette {
    if (!enabled || sampled == null) {
        val plain = headerContrast(null, elevated, onSurface)
        return AlbumArtPalette(
            accent = null,
            headerTop = plain.top,
            headerOn = plain.onTop,
            blurDp = 0f,
        )
    }
    val header = headerContrast(sampled, surface, onSurface)
    return AlbumArtPalette(
        accent = sampled,
        headerTop = header.top,
        headerOn = header.onTop,
        blurDp = artworkBackdropBlur(blurFraction, sdkInt),
    )
}
