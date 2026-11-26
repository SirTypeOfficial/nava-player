// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import java.util.LinkedHashMap

/**
 * Cover colour: vibrant, then dominant, then muted.
 * Cached per album id or artwork key, least-recently used.
 */
internal object ArtworkPalette {
    fun pick(vibrant: Int?, dominant: Int?, muted: Int?): Int? =
        io.github.sirtypeofficial.nava.designsystem.pickAlbumArtAccent(vibrant, dominant, muted)

    fun key(albumId: Long? = null, artworkKey: String? = null): String? {
        val album = albumId?.takeIf { it != 0L }
        if (album != null) return "album:$album"
        val art = artworkKey?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return "art:$art"
    }
}

internal class ArtworkPaletteCache(private val limit: Int = 64) {
    private val values = object : LinkedHashMap<String, Int>(limit.coerceAtLeast(1), 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Int>?): Boolean = size > limit
    }

    fun get(key: String): Int? = synchronized(values) { values[key] }

    fun put(key: String, rgb: Int) {
        synchronized(values) { values[key] = rgb }
    }

    /** Returns the stored colour. [load] runs only on a miss. */
    fun getOrLoad(key: String, load: () -> Int?): Int? {
        synchronized(values) { values[key] }?.let { return it }
        val loaded = load() ?: return null
        return synchronized(values) { values[key] ?: loaded.also { values[key] = it } }
    }

    fun size(): Int = synchronized(values) { values.size }
}

internal val artworkPaletteCache = ArtworkPaletteCache()
