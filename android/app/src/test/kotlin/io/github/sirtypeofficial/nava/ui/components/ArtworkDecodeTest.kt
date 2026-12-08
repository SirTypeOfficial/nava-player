// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Row covers stay small. The player and a wide header share one cap, and a different size is a different cache entry. */
class ArtworkDecodeTest {
    @Test
    fun decodeEdgeUsesTheRowDefaultUntilMeasuredAndCapsThePlayer() {
        assertEquals(ARTWORK_ROW_PX, artworkDecodeEdge(0))
        assertEquals(ARTWORK_ROW_PX, artworkDecodeEdge(-4))
        assertEquals(128, artworkDecodeEdge(128))
        assertEquals(ARTWORK_MAX_PX, artworkDecodeEdge(ARTWORK_MAX_PX))
        assertEquals(ARTWORK_MAX_PX, artworkDecodeEdge(4_000))
    }

    @Test
    fun cacheKeyChangesWithTheDecodeEdge() {
        assertNotEquals(songArtworkCacheKey(1L, 2L, 128), songArtworkCacheKey(1L, 2L, 512))
        assertEquals(songArtworkCacheKey(1L, 2L, 9_000), songArtworkCacheKey(1L, 2L, ARTWORK_MAX_PX))
    }

    @Test
    fun requestStoresTheClampedEdge() {
        assertEquals(ARTWORK_MAX_PX, rowArtworkRequest(5L, 7L, 2_000)?.edgePx)
        assertEquals(96, rowArtworkRequest(5L, null, 96)?.edgePx)
        assertNull(rowArtworkRequest(0L, 0L, 400))
    }
}
