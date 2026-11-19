// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pre-written acceptance test for item m6 (huge / corrupt embedded art must never OOM). Agents must not edit. */
class ArtworkBudgetTest {
    @Test
    fun normalCoversKeepTheirSampleSize() {
        assertEquals(1, artworkSampleSize(300, 300, 300))
        assertEquals(2, artworkSampleSize(600, 600, 300))
        assertEquals(16, artworkSampleSize(6000, 6000, 300))
        assertEquals(1, artworkSampleSize(0, 0, 300))
        assertEquals(1, artworkSampleSize(-5, 10, 300))
    }

    @Test
    fun extremeAspectRatiosStayInsideThePixelBudget() {
        assertEquals(1, artworkSampleSize(20_000, 8, 300))
        val wide = artworkSampleSize(100_000, 200, 300)
        assertEquals(4, wide)
        val huge = artworkSampleSize(Int.MAX_VALUE, Int.MAX_VALUE, 300)
        assertTrue(huge > 1)
        val w = Int.MAX_VALUE.toLong() / huge
        assertTrue(w * w <= MAX_DECODE_PIXELS)
    }

    @Test
    fun oversizedOrEmptyPictureBytesAreSkipped() {
        assertTrue(artworkBytesAllowed(1))
        assertTrue(artworkBytesAllowed(MAX_EMBEDDED_ART_BYTES))
        assertFalse(artworkBytesAllowed(0))
        assertFalse(artworkBytesAllowed(MAX_EMBEDDED_ART_BYTES + 1))
    }
}
