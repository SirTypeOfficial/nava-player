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
        val cache = ArtworkAccentCache(limit = 2)
        cache.put(1L, 11)
        cache.put(2L, 22)
        cache.put(3L, 33)
        assertEquals(2, cache.size())
        assertEquals(33, cache.get(3L))
        assertTrue(cache.get(1L) == null || cache.get(2L) == null)
    }
}
