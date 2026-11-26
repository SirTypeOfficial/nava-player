// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

data class ResolvedTheme(
    val dark: Boolean,
    val amoled: Boolean,
    val style: NavaDesignStyle,
    val accent: Int?,
    val useDynamic: Boolean,
)

/**
 * One resolution for the whole app.
 * System follows [systemInDarkTheme]. Light and Dark ignore it.
 * AMOLED is dark plus black. A stored pure-black flag still forces black when the
 * resolved appearance is dark.
 * Wallpaper colors apply only for Material 3 when [dynamicColorAvailable] is true.
 */
fun resolveTheme(
    settings: ThemeSettings,
    dynamicColorAvailable: Boolean,
    systemInDarkTheme: Boolean,
): ResolvedTheme {
    val dark = when (settings.mode) {
        ThemeMode.Light -> false
        ThemeMode.Dark, ThemeMode.Amoled -> true
        ThemeMode.System -> systemInDarkTheme
    }
    val black = settings.mode == ThemeMode.Amoled || (settings.amoled && dark)
    val dynamic = settings.style == NavaDesignStyle.Material3 && dynamicColorAvailable
    return ResolvedTheme(
        dark = dark,
        amoled = black,
        style = settings.style,
        accent = settings.accent,
        useDynamic = dynamic,
    )
}

/**
 * Segment shown in Settings. Dark plus the old black-background flag reads as AMOLED.
 * System keeps its own segment; the flag still applies when the device is dark.
 */
fun displayedThemeMode(mode: ThemeMode, amoled: Boolean): ThemeMode = when {
    mode == ThemeMode.Amoled -> ThemeMode.Amoled
    mode == ThemeMode.Dark && amoled -> ThemeMode.Amoled
    else -> mode
}

data class WidgetPalette(
    val surface: Int,
    val onSurface: Int,
    val primary: Int,
    val secondary: Int,
    val cornerDp: Float,
)

/** Colors and corner Glance can paint. Glass blur is not part of the widget. */
fun widgetPalette(
    scheme: ColorScheme,
    cornerScale: Float,
    style: NavaDesignStyle = NavaDesignStyle.ImmersiveAudio,
): WidgetPalette {
    val shapes = navaShapes(cornerScale, style)
    return WidgetPalette(
        surface = colorToArgb(scheme.surface),
        onSurface = colorToArgb(scheme.onSurface),
        primary = colorToArgb(scheme.primary),
        secondary = colorToArgb(scheme.secondary),
        cornerDp = shapes.large.value,
    )
}

fun colorToArgb(color: Color): Int {
    val alpha = (color.alpha * 255f).roundToInt().coerceIn(0, 255)
    val red = (color.red * 255f).roundToInt().coerceIn(0, 255)
    val green = (color.green * 255f).roundToInt().coerceIn(0, 255)
    val blue = (color.blue * 255f).roundToInt().coerceIn(0, 255)
    return (alpha shl 24) or (red shl 16) or (green shl 8) or blue
}
