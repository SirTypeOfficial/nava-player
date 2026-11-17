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

private val inkVariantLight = Color(0xFFE4E2DE)
private val inkVariantDark = Color(0xFF333538)
private val onSurfaceLight = Color(0xFF1A1C1E)
private val onSurfaceDark = Color(0xFFE2E2E6)
private val onVariantLight = Color(0xFF44474C)
private val onVariantDark = Color(0xFFC4C6CD)
private val outlineLight = Color(0xFF74777D)
private val outlineDark = Color(0xFF8E9099)
private val errorLight = Color(0xFFBA1A1A)
private val errorDark = Color(0xFFFFB4AB)
private val onErrorLight = Color(0xFFFFFFFF)
private val onErrorDark = Color(0xFF690005)

private data class Seed(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val background: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color? = null,
)

fun buildColorScheme(
    source: ThemeSource,
    dark: Boolean,
    amoled: Boolean,
    dynamic: ColorScheme? = null,
): ColorScheme {
    val base = when (source) {
        is ThemeSource.Dynamic -> dynamic ?: presetScheme(ThemePreset.Nava, dark)
        is ThemeSource.Preset -> presetScheme(ThemePreset.fromId(source.id), dark)
        is ThemeSource.Accent -> accentScheme(source.argb, dark)
    }
    return if (dark && amoled) base.amoledBlack() else base
}

private fun presetScheme(preset: ThemePreset, dark: Boolean): ColorScheme {
    val seed = if (dark) preset.darkSeed() else preset.lightSeed()
    val built = scheme(dark, seed)
    return if (preset == ThemePreset.Nava && dark) built.navaDarkLayers() else built
}

private fun ThemePreset.lightSeed(): Seed = when (this) {
    ThemePreset.Nava -> Seed(
        primary = Color(0xFF0B6E3A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC8EED6),
        onPrimaryContainer = Color(0xFF062816),
        background = Color(0xFFF6F6F6),
        surface = Color(0xFFF6F6F6),
        onSurface = Color(0xFF121212),
        surfaceVariant = Color(0xFFE8E8E8),
    )
    ThemePreset.Ink -> Seed(
        primary = Color(0xFF1B3A4B),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD3E5F0),
        onPrimaryContainer = Color(0xFF0B1E29),
        background = Color(0xFFF7F5F2),
        surface = Color(0xFFF7F5F2),
        onSurface = onSurfaceLight,
        surfaceVariant = inkVariantLight,
    )
    ThemePreset.Ocean -> Seed(
        primary = Color(0xFF0F5F78),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC5EAF3),
        onPrimaryContainer = Color(0xFF042028),
        background = Color(0xFFF4F8F9),
        surface = Color(0xFFF4F8F9),
        onSurface = Color(0xFF191C1E),
    )
    ThemePreset.Forest -> Seed(
        primary = Color(0xFF1B5E20),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC8E6C9),
        onPrimaryContainer = Color(0xFF0D3312),
        background = Color(0xFFF4F8F4),
        surface = Color(0xFFF4F8F4),
        onSurface = Color(0xFF191C19),
    )
    ThemePreset.Sunset -> Seed(
        primary = Color(0xFFB45309),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDCC2),
        onPrimaryContainer = Color(0xFF3B1E00),
        background = Color(0xFFFBF7F4),
        surface = Color(0xFFFBF7F4),
        onSurface = Color(0xFF1C1B19),
    )
    ThemePreset.Rose -> Seed(
        primary = Color(0xFF9D174D),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFD9E2),
        onPrimaryContainer = Color(0xFF3F0018),
        background = Color(0xFFFBF6F7),
        surface = Color(0xFFFBF6F7),
        onSurface = Color(0xFF1C191A),
    )
    ThemePreset.Lavender -> Seed(
        primary = Color(0xFF6D28D9),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE9D5FF),
        onPrimaryContainer = Color(0xFF2E1065),
        background = Color(0xFFF7F5FB),
        surface = Color(0xFFF7F5FB),
        onSurface = Color(0xFF1B1A1E),
    )
}

private fun ThemePreset.darkSeed(): Seed = when (this) {
    ThemePreset.Nava -> Seed(
        primary = Color(0xFF1DB954),
        onPrimary = Color(0xFF001F0C),
        primaryContainer = Color(0xFF14532D),
        onPrimaryContainer = Color(0xFFC8F5D4),
        background = Color(0xFF121212),
        surface = Color(0xFF121212),
        onSurface = Color(0xFFF2F2F2),
        surfaceVariant = Color(0xFF2A2A2A),
    )
    ThemePreset.Ink -> Seed(
        primary = Color(0xFF9ECAE1),
        onPrimary = Color(0xFF003248),
        primaryContainer = Color(0xFF1B3A4B),
        onPrimaryContainer = Color(0xFFD3E5F0),
        background = Color(0xFF121416),
        surface = Color(0xFF121416),
        onSurface = onSurfaceDark,
        surfaceVariant = inkVariantDark,
    )
    ThemePreset.Ocean -> Seed(
        primary = Color(0xFF8AD4EA),
        onPrimary = Color(0xFF003543),
        primaryContainer = Color(0xFF0F5F78),
        onPrimaryContainer = Color(0xFFC5EAF3),
        background = Color(0xFF101416),
        surface = Color(0xFF101416),
        onSurface = Color(0xFFE1E3E4),
    )
    ThemePreset.Forest -> Seed(
        primary = Color(0xFFA5D6A7),
        onPrimary = Color(0xFF0D3312),
        primaryContainer = Color(0xFF1B5E20),
        onPrimaryContainer = Color(0xFFC8E6C9),
        background = Color(0xFF101411),
        surface = Color(0xFF101411),
        onSurface = Color(0xFFE1E3E1),
    )
    ThemePreset.Sunset -> Seed(
        primary = Color(0xFFFDBA74),
        onPrimary = Color(0xFF4A2800),
        primaryContainer = Color(0xFFB45309),
        onPrimaryContainer = Color(0xFFFFDCC2),
        background = Color(0xFF161310),
        surface = Color(0xFF161310),
        onSurface = Color(0xFFE6E1E5),
    )
    ThemePreset.Rose -> Seed(
        primary = Color(0xFFF9A8D4),
        onPrimary = Color(0xFF5C1130),
        primaryContainer = Color(0xFF9D174D),
        onPrimaryContainer = Color(0xFFFFD9E2),
        background = Color(0xFF161214),
        surface = Color(0xFF161214),
        onSurface = Color(0xFFE6E1E3),
    )
    ThemePreset.Lavender -> Seed(
        primary = Color(0xFFC4B5FD),
        onPrimary = Color(0xFF3B0764),
        primaryContainer = Color(0xFF6D28D9),
        onPrimaryContainer = Color(0xFFE9D5FF),
        background = Color(0xFF141318),
        surface = Color(0xFF141318),
        onSurface = Color(0xFFE4E1E6),
    )
}

private fun scheme(dark: Boolean, seed: Seed): ColorScheme {
    val variant = seed.surfaceVariant ?: mix(if (dark) inkVariantDark else inkVariantLight, seed.primary, 0.06f)
    val built = if (dark) {
        darkColorScheme(
            primary = seed.primary,
            onPrimary = seed.onPrimary,
            primaryContainer = seed.primaryContainer,
            onPrimaryContainer = seed.onPrimaryContainer,
            secondary = seed.primary,
            onSecondary = seed.onPrimary,
            secondaryContainer = seed.primary,
            onSecondaryContainer = seed.onPrimary,
            tertiary = seed.primary,
            onTertiary = seed.onPrimary,
            tertiaryContainer = seed.primary,
            onTertiaryContainer = seed.onPrimary,
            background = seed.background,
            surface = seed.surface,
            onBackground = seed.onSurface,
            onSurface = seed.onSurface,
            surfaceVariant = variant,
            onSurfaceVariant = onVariantDark,
            outline = outlineDark,
            error = errorDark,
            onError = onErrorDark,
        )
    } else {
        lightColorScheme(
            primary = seed.primary,
            onPrimary = seed.onPrimary,
            primaryContainer = seed.primaryContainer,
            onPrimaryContainer = seed.onPrimaryContainer,
            secondary = seed.primary,
            onSecondary = seed.onPrimary,
            secondaryContainer = seed.primary,
            onSecondaryContainer = seed.onPrimary,
            tertiary = seed.primary,
            onTertiary = seed.onPrimary,
            tertiaryContainer = seed.primary,
            onTertiaryContainer = seed.onPrimary,
            background = seed.background,
            surface = seed.surface,
            onBackground = seed.onSurface,
            onSurface = seed.onSurface,
            surfaceVariant = variant,
            onSurfaceVariant = onVariantLight,
            outline = outlineLight,
            error = errorLight,
            onError = onErrorLight,
        )
    }
    return built.withContainerLadder(dark)
}

private fun accentScheme(argb: Int, dark: Boolean): ColorScheme {
    val accent = Color(argb.toLong() and 0xFFFFFFFF)
    val seed = if (dark) {
        Seed(
            // 0.45 keeps onPrimary text at WCAG AA for the default accent.
            primary = mix(accent, Color.White, 0.45f),
            onPrimary = onSurfaceLight,
            primaryContainer = mix(accent, Color.Black, 0.45f),
            onPrimaryContainer = mix(accent, Color.White, 0.8f),
            background = Color(0xFF121416),
            surface = Color(0xFF121416),
            onSurface = onSurfaceDark,
        )
    } else {
        Seed(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = mix(accent, Color.White, 0.82f),
            onPrimaryContainer = mix(accent, Color.Black, 0.75f),
            background = Color(0xFFF7F5F2),
            surface = Color(0xFFF7F5F2),
            onSurface = onSurfaceLight,
        )
    }
    return scheme(dark, seed)
}

private fun ColorScheme.withContainerLadder(dark: Boolean): ColorScheme {
    fun step(amount: Float): Color = if (dark) mix(surface, Color.White, amount) else mix(surface, Color.Black, amount)
    return copy(
        surfaceContainerLowest = if (dark) surface else step(0.02f),
        surfaceContainerLow = step(0.04f),
        surfaceContainer = step(if (dark) 0.06f else 0.06f),
        surfaceContainerHigh = step(if (dark) 0.08f else 0.08f),
        surfaceContainerHighest = step(if (dark) 0.11f else 0.10f),
    )
}

private fun ColorScheme.navaDarkLayers(): ColorScheme = copy(
    surfaceContainerLow = Color(0xFF1E1E1E),
    surfaceContainer = Color(0xFF242424),
    surfaceContainerHigh = Color(0xFF2A2A2A),
    surfaceContainerHighest = Color(0xFF323232),
)

private fun ColorScheme.amoledBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color.Black,
    surfaceContainer = Color.Black,
    surfaceContainerHigh = Color.Black,
    surfaceContainerHighest = Color.Black,
)

fun builtInSchemes(): List<Pair<String, ColorScheme>> {
    val presets = ThemePreset.entries.flatMap { preset ->
        val source = ThemeSource.Preset(preset.id)
        listOf(
            "${preset.id}-light" to buildColorScheme(source, dark = false, amoled = false),
            "${preset.id}-dark" to buildColorScheme(source, dark = true, amoled = false),
            "${preset.id}-amoled" to buildColorScheme(source, dark = true, amoled = true),
        )
    }
    val accents = ThemeAccents.flatMap { swatch ->
        val source = ThemeSource.Accent(swatch.argb)
        listOf(
            "accent-${swatch.name}-light" to buildColorScheme(source, dark = false, amoled = false),
            "accent-${swatch.name}-dark" to buildColorScheme(source, dark = true, amoled = false),
            "accent-${swatch.name}-amoled" to buildColorScheme(source, dark = true, amoled = true),
        )
    }
    return presets + accents
}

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
    // Color is a value class. A smart-cast of accent is not part of the stable
    // type of a var that this loop reassigns, so top must be declared non-null.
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
