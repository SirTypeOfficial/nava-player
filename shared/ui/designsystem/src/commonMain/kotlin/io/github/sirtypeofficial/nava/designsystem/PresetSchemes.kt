// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

private val lightError = Color(0xFFBA1A1A)
private val lightOnError = Color(0xFFFFFFFF)
private val lightErrorContainer = Color(0xFFFFDAD6)
private val lightOnErrorContainer = Color(0xFF410002)
private val darkErrorContainer = Color(0xFF93000A)
private val darkOnErrorContainer = Color(0xFFFFDAD6)
private val lightPrimaryContainer = Color(0xFFC8EED6)
private val lightOnPrimaryContainer = Color(0xFF062816)
private val darkPrimaryContainer = Color(0xFF0B6E3A)

/**
 * Style palette, then an optional accent override, then pure black.
 * Material 3 uses [dynamic] when it is present. The style id stays on the settings.
 */
fun buildColorScheme(
    style: NavaDesignStyle,
    dark: Boolean,
    amoled: Boolean,
    accent: Int? = null,
    dynamic: ColorScheme? = null,
): ColorScheme {
    val base = if (style == NavaDesignStyle.Material3 && dynamic != null) {
        dynamic
    } else {
        paletteScheme(style, dark)
    }
    val tinted = if (accent != null) applyAccentOverride(base, accent) else base
    return if (dark && amoled) tinted.pureBlack() else tinted
}

fun builtInSchemes(): List<Pair<String, ColorScheme>> =
    NavaDesignStyle.entries.flatMap { style ->
        listOf(
            "${style.id}-light" to buildColorScheme(style, dark = false, amoled = false),
            "${style.id}-dark" to buildColorScheme(style, dark = true, amoled = false),
            "${style.id}-amoled" to buildColorScheme(style, dark = true, amoled = true),
        )
    }

/**
 * [#101114] or [#F5F5F5], whichever clears 4.5:1 on [fill].
 * Null means neither does, and the caller keeps the style primary.
 */
fun onPrimaryFor(fill: Color): Color? {
    val darkOk = clearsContrast(NavaPalette.onPrimary, fill, 4.5)
    val lightOk = clearsContrast(NavaPalette.textPrimary, fill, 4.5)
    return when {
        darkOk && lightOk -> {
            val darkRatio = contrastRatio(NavaPalette.onPrimary, fill)
            val lightRatio = contrastRatio(NavaPalette.textPrimary, fill)
            if (darkRatio >= lightRatio) NavaPalette.onPrimary else NavaPalette.textPrimary
        }
        darkOk -> NavaPalette.onPrimary
        lightOk -> NavaPalette.textPrimary
        else -> null
    }
}

internal fun applyAccentOverride(scheme: ColorScheme, argb: Int): ColorScheme {
    val fill = Color(argb.toLong() and 0xFFFFFFFF)
    val on = onPrimaryFor(fill) ?: return scheme
    return scheme.copy(
        primary = fill,
        onPrimary = on,
        primaryContainer = fill,
        onPrimaryContainer = on,
    )
}

private fun paletteScheme(style: NavaDesignStyle, dark: Boolean): ColorScheme {
    val background = when {
        dark && style == NavaDesignStyle.Retro -> NavaPalette.retroBackground
        dark -> NavaPalette.background
        else -> NavaPalette.lightBackground
    }
    val surface = if (dark) NavaPalette.surface else NavaPalette.lightSurface
    val elevated = if (dark) NavaPalette.elevated else NavaPalette.lightElevated
    val text = if (dark) NavaPalette.textPrimary else NavaPalette.lightText
    val muted = if (dark) NavaPalette.textSecondary else NavaPalette.lightTextSecondary
    val divider = if (dark) NavaPalette.divider else NavaPalette.lightDivider
    val error = if (dark) NavaPalette.error else lightError
    val onError = if (dark) NavaPalette.onError else lightOnError
    val errorContainer = if (dark) darkErrorContainer else lightErrorContainer
    val onErrorContainer = if (dark) darkOnErrorContainer else lightOnErrorContainer
    val primaryContainer = if (dark) darkPrimaryContainer else lightPrimaryContainer
    val onPrimaryContainer = if (dark) NavaPalette.textPrimary else lightOnPrimaryContainer
    val roles = if (dark) {
        darkColorScheme(
            primary = NavaPalette.primary,
            onPrimary = NavaPalette.onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = NavaPalette.secondary,
            onSecondary = NavaPalette.onSecondary,
            secondaryContainer = NavaPalette.secondary,
            onSecondaryContainer = NavaPalette.onSecondary,
            tertiary = NavaPalette.accent,
            onTertiary = NavaPalette.onAccent,
            tertiaryContainer = NavaPalette.accent,
            onTertiaryContainer = NavaPalette.onAccent,
            background = background,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = elevated,
            onSurfaceVariant = muted,
            outline = divider,
            outlineVariant = divider,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            scrim = NavaPalette.scrim,
        )
    } else {
        lightColorScheme(
            primary = NavaPalette.primary,
            onPrimary = NavaPalette.onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = NavaPalette.secondary,
            onSecondary = NavaPalette.onSecondary,
            secondaryContainer = NavaPalette.secondary,
            onSecondaryContainer = NavaPalette.onSecondary,
            tertiary = NavaPalette.accent,
            onTertiary = NavaPalette.onAccent,
            tertiaryContainer = NavaPalette.accent,
            onTertiaryContainer = NavaPalette.onAccent,
            background = background,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = elevated,
            onSurfaceVariant = muted,
            outline = divider,
            outlineVariant = divider,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            scrim = NavaPalette.scrim,
        )
    }
    return roles.copy(
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = mix(surface, elevated, 0.5f),
        surfaceContainerHigh = elevated,
        surfaceContainerHighest = mix(elevated, text, 0.08f),
    )
}

private fun ColorScheme.pureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color.Black,
    surfaceContainer = NavaPalette.pureBlackElevated,
    surfaceContainerHigh = NavaPalette.pureBlackElevated,
    surfaceContainerHighest = NavaPalette.pureBlackElevated,
    surfaceVariant = NavaPalette.pureBlackElevated,
    onBackground = NavaPalette.textPrimary,
    onSurface = NavaPalette.textPrimary,
)

fun contrastRatio(foreground: Color, background: Color): Double {
    val lighter = max(foreground.relativeLuminance(), background.relativeLuminance())
    val darker = min(foreground.relativeLuminance(), background.relativeLuminance())
    return (lighter + 0.05) / (darker + 0.05)
}

fun readableAccent(accent: Color, behind: Color, fallback: Color, minimum: Double = 4.5): Color =
    if (contrastRatio(accent, behind) + 0.001 >= minimum) accent else fallback

fun lerpColor(start: Color, stop: Color, fraction: Float): Color =
    mix(start, stop, fraction.coerceIn(0f, 1f))

data class HeaderContrast(val top: Color, val onTop: Color)

/**
 * Gradient top and the title colour for a cover-art header.
 * The on-colour must clear WCAG AA on both [top] and [surface], because the
 * gradient fades into the theme surface. A null accent keeps [surface].
 * The top is pulled toward [surface] (and slightly darker) until a pair passes.
 */
fun headerContrast(
    accent: Color?,
    surface: Color,
    onSurface: Color,
    minimum: Double = 4.5,
): HeaderContrast {
    val seed = accent ?: return HeaderContrast(surface, onColorFor(surface, onSurface, minimum))
    var top: Color = seed
    repeat(16) {
        val on = onColorForBoth(top, surface, onSurface, minimum)
        if (on != null) return HeaderContrast(top, on)
        top = mix(mix(top, surface, 0.22f), Color.Black, 0.06f)
    }
    return HeaderContrast(surface, onColorFor(surface, onSurface, minimum))
}

private fun onColorForBoth(top: Color, surface: Color, onSurface: Color, minimum: Double): Color? {
    val passing = listOf(onSurface, Color.White, Color.Black).filter { color ->
        clearsContrast(color, top, minimum) && clearsContrast(color, surface, minimum)
    }
    return passing.maxByOrNull { contrastRatio(it, top) }
}

private fun onColorFor(background: Color, preferred: Color, minimum: Double): Color {
    if (clearsContrast(preferred, background, minimum)) return preferred
    val white = contrastRatio(Color.White, background)
    val black = contrastRatio(Color.Black, background)
    return if (white >= black) Color.White else Color.Black
}

private fun clearsContrast(foreground: Color, background: Color, minimum: Double): Boolean =
    contrastRatio(foreground, background) + 0.001 >= minimum

fun tintKeepingContrast(
    base: Color,
    tint: Color,
    text: Color,
    maxAmount: Float,
    minimum: Double = 4.5,
): Color {
    val cap = maxAmount.coerceIn(0f, 1f)
    if (contrastRatio(text, mix(base, tint, cap)) + 0.001 >= minimum) return mix(base, tint, cap)
    var low = 0f
    var high = cap
    repeat(8) {
        val mid = (low + high) / 2f
        if (contrastRatio(text, mix(base, tint, mid)) + 0.001 >= minimum) low = mid else high = mid
    }
    return mix(base, tint, low)
}

private fun Color.relativeLuminance(): Double {
    fun channel(value: Float): Double {
        val encoded = value.toDouble()
        return if (encoded <= 0.04045) encoded / 12.92 else ((encoded + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(red) + 0.7152 * channel(green) + 0.0722 * channel(blue)
}

internal fun mix(from: Color, to: Color, amount: Float): Color = Color(
    red = from.red + (to.red - from.red) * amount,
    green = from.green + (to.green - from.green) * amount,
    blue = from.blue + (to.blue - from.blue) * amount,
    alpha = from.alpha + (to.alpha - from.alpha) * amount,
)
