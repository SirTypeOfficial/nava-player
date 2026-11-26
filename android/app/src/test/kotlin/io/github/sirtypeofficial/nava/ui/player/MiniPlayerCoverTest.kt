// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * While the mini player is dragged, the art slot stays filled and a missing neighbor cannot
 * slide the current cover away. Play and next stay outside that slot.
 */
class MiniPlayerCoverTest {
    @Test
    fun dragKeepsACoverInTheArtSlot() {
        val width = 300f
        listOf(false, true).forEach { rtl ->
            listOf(-300f, -150f, 0f, 150f, 300f).forEach { offset ->
                assertTrue(slotCovered(offset, width, rtl))
            }
        }
    }

    @Test
    fun missingNeighborOnlyPeeksSoTheCurrentCoverStays() {
        val width = 300f
        listOf(-width, width, -20f, 20f).forEach { total ->
            val shown = miniShownDrag(total, width, allowed = false)
            assertTrue(abs(shown) <= width * MINI_EDGE_PEEK + 0.01f)
            assertTrue(currentVisibleFraction(shown, width) >= 1f - MINI_EDGE_PEEK - 0.01f)
        }
    }

    private fun slotCovered(offset: Float, width: Float, rtl: Boolean): Boolean {
        val base = miniIncomingBase(offset, width, rtl)
        val steps = 32
        for (step in 0 until steps) {
            val x = width * (step + 0.5f) / steps
            val onCurrent = x >= offset && x < offset + width
            val incomingLeft = offset + base
            val onIncoming = x >= incomingLeft && x < incomingLeft + width
            if (!onCurrent && !onIncoming) return false
        }
        return true
    }

    private fun currentVisibleFraction(offset: Float, width: Float): Float {
        val left = maxOf(0f, offset)
        val right = minOf(width, offset + width)
        return ((right - left) / width).coerceIn(0f, 1f)
    }
}
