// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import kotlin.math.pow

internal enum class SearchBrowse {
    Artists,
    Albums,
    Folders,
    Telegram,
    Genres,
    Playlists,
}

internal fun searchBrowseTiles(hasGenres: Boolean): List<SearchBrowse> = buildList {
    add(SearchBrowse.Artists)
    add(SearchBrowse.Albums)
    add(SearchBrowse.Folders)
    add(SearchBrowse.Telegram)
    if (hasGenres) add(SearchBrowse.Genres)
    add(SearchBrowse.Playlists)
}

internal fun browseTileColor(index: Int, swatches: List<Int>): Int = swatches[index % swatches.size]

/** True when black text has at least as much contrast as white on this sRGB color. */
internal fun labelIsBlack(argb: Int): Boolean {
    val red = (argb shr 16) and 0xFF
    val green = (argb shr 8) and 0xFF
    val blue = argb and 0xFF
    val luminance = relativeLuminance(red, green, blue)
    return contrast(luminance, 0.0) >= contrast(luminance, 1.0)
}

private fun relativeLuminance(red: Int, green: Int, blue: Int): Double {
    fun channel(value: Int): Double {
        val s = value / 255.0
        return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(red) + 0.7152 * channel(green) + 0.0722 * channel(blue)
}

private fun contrast(lighterCandidate: Double, darkerCandidate: Double): Double {
    val lighter = maxOf(lighterCandidate, darkerCandidate)
    val darker = minOf(lighterCandidate, darkerCandidate)
    return (lighter + 0.05) / (darker + 0.05)
}
