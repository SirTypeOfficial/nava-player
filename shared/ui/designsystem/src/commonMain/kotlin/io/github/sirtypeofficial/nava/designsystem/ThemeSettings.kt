// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

enum class ThemeMode {
    System,
    Light,
    Dark,
    Amoled,
}

sealed interface ThemeSource {
    data class Preset(val id: String) : ThemeSource

    data object Dynamic : ThemeSource

    data class Accent(val argb: Int) : ThemeSource
}

enum class ThemePreset(val id: String) {
    Nava("nava"),
    Ink("ink"),
    Ocean("ocean"),
    Forest("forest"),
    Sunset("sunset"),
    Rose("rose"),
    Lavender("lavender"),
    ;

    companion object {
        fun fromId(id: String): ThemePreset = entries.firstOrNull { it.id == id } ?: Nava
    }
}

data class ThemeSettings(
    val mode: ThemeMode = ThemeMode.Dark,
    val amoled: Boolean = false,
    val source: ThemeSource = ThemeSource.Preset(ThemePreset.Nava.id),
    val cornerScale: Float = NavaCornerScale.DEFAULT,
    val glassIntensity: Float = NavaGlassIntensity.DEFAULT,
    val reduceMotion: Boolean = false,
)

typealias ThemeSpec = ThemeSettings

data class AccentSwatch(val argb: Int, val name: String)

/** Built-in accent chips. [name] is the English TalkBack name; the app localizes it. */
val ThemeAccents: List<AccentSwatch> = listOf(
    AccentSwatch(0xFF1B3A4B.toInt(), "Ink"),
    AccentSwatch(0xFF0F5F78.toInt(), "Ocean"),
    AccentSwatch(0xFF1B5E20.toInt(), "Forest"),
    AccentSwatch(0xFFB45309.toInt(), "Amber"),
    AccentSwatch(0xFF9D174D.toInt(), "Rose"),
    AccentSwatch(0xFF6D28D9.toInt(), "Violet"),
    AccentSwatch(0xFFB91C1C.toInt(), "Crimson"),
    AccentSwatch(0xFF0F766E.toInt(), "Teal"),
    AccentSwatch(0xFF1D4ED8.toInt(), "Blue"),
    AccentSwatch(0xFF374151.toInt(), "Slate"),
)

val ThemeAccentSwatches: List<Int> = ThemeAccents.map { it.argb }
