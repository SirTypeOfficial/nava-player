// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import androidx.compose.ui.graphics.Color
import io.github.sirtypeofficial.nava.designsystem.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkAccentTest {
    @Test
    fun `vibrant wins then dominant then muted`() {
        assertEquals(1, pickArtworkAccent(1, 2, 3))
        assertEquals(2, pickArtworkAccent(null, 2, 3))
        assertEquals(3, pickArtworkAccent(null, null, 3))
        assertNull(pickArtworkAccent(null, null, null))
    }

    @Test
    fun fillFallsBackToSurfaceAndMixesAccent() {
        val surface = Color(0xFF121212)
        val text = Color.White
        assertEquals(surface, miniPlayerFill(surface, null, text))
        val tinted = miniPlayerFill(surface, Color(0xFFE53935), text)
        assertTrue(tinted != surface)
        assertTrue(contrastRatio(text, tinted) + 0.001 >= 4.5)
    }

    @Test
    fun cacheIsKeyedByAlbumAndDropsTheOldestSlot() {
        assertNull(artworkAccentKey(null))
        assertNull(artworkAccentKey(0L))
        assertEquals(9L, artworkAccentKey(9L))
        assertEquals("album:9", ArtworkPalette.key(9L))
        assertEquals("art:cover", ArtworkPalette.key(albumId = 0L, artworkKey = "cover"))
        assertNull(ArtworkPalette.key(0L, " "))
        val cache = ArtworkPaletteCache(limit = 2)
        cache.put("album:1", 11)
        cache.put("album:2", 22)
        cache.put("album:3", 33)
        assertEquals(2, cache.size())
        assertEquals(33, cache.get("album:3"))
        assertTrue(cache.get("album:1") == null || cache.get("album:2") == null)
    }

    @Test
    fun cacheHitSkipsReloadAndKeepsTheRecentlyUsedKey() {
        val cache = ArtworkPaletteCache(limit = 2)
        var loads = 0
        val key = ArtworkPalette.key(4L)!!
        assertEquals(42, cache.getOrLoad(key) { loads += 1; 42 })
        assertEquals(42, cache.getOrLoad(key) { loads += 1; 99 })
        assertEquals(1, loads)
        cache.put("album:a", 1)
        cache.put("album:b", 2)
        assertEquals(1, cache.get("album:a"))
        cache.put("album:c", 3)
        assertNull(cache.get("album:b"))
        assertEquals(1, cache.get("album:a"))
        assertEquals(3, cache.get("album:c"))
    }
}
