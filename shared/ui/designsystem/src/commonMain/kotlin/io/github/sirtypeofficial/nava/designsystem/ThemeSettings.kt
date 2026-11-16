// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

enum class ThemeMode {
    System,
    Light,
    Dark,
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

val ThemeAccentSwatches: List<Int> = listOf(
    0xFF1B3A4B,
    0xFF0F5F78,
    0xFF1B5E20,
    0xFFB45309,
    0xFF9D174D,
    0xFF6D28D9,
    0xFFB91C1C,
    0xFF0F766E,
    0xFF1D4ED8,
    0xFF374151,
).map { it.toInt() }
