// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val inkVariantLight = Color(0xFFE4E2DE)
private val inkVariantDark = Color(0xFF333538)
private val secondaryLight = Color(0xFF5C5346)
private val secondaryDark = Color(0xFFD4C4B0)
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
        is ThemeSource.Dynamic -> dynamic ?: presetScheme(ThemePreset.Ink, dark)
        is ThemeSource.Preset -> presetScheme(ThemePreset.fromId(source.id), dark)
        is ThemeSource.Accent -> accentScheme(source.argb, dark)
    }
    return if (dark && amoled) base.amoledBlack() else base
}

private fun presetScheme(preset: ThemePreset, dark: Boolean): ColorScheme {
    val seed = if (dark) preset.darkSeed() else preset.lightSeed()
    return scheme(dark, seed)
}

private fun ThemePreset.lightSeed(): Seed = when (this) {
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
            secondary = secondaryDark,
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
            secondary = secondaryLight,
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
    val accent = ThemeSource.Accent(ThemeAccentSwatches.first())
    val accents = listOf(
        "accent-light" to buildColorScheme(accent, dark = false, amoled = false),
        "accent-dark" to buildColorScheme(accent, dark = true, amoled = false),
        "accent-amoled" to buildColorScheme(accent, dark = true, amoled = true),
    )
    return presets + accents
}

internal fun mix(from: Color, to: Color, amount: Float): Color = Color(
    red = from.red + (to.red - from.red) * amount,
    green = from.green + (to.green - from.green) * amount,
    blue = from.blue + (to.blue - from.blue) * amount,
    alpha = from.alpha + (to.alpha - from.alpha) * amount,
)
