// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Updated by the operator for 0.8.5 item m5 (owner backlog #5, t105u/t106u): dragging the mini player to the LEFT
 * plays the NEXT song and to the RIGHT the PREVIOUS song (same as the full-player artwork swipe). RTL mirrors it.
 * Agents must not edit.
 */
class MiniPlayerSkipTest {
    private val threshold = 64f

    @Test
    fun swipeLeftSkipsNextAndRightSkipsPrevious() {
        assertEquals(MiniSkip.Next, miniPlayerSkip(-threshold, 0f, threshold, rtl = false))
        assertEquals(MiniSkip.Previous, miniPlayerSkip(threshold, 0f, threshold, rtl = false))
        assertEquals(MiniSkip.Next, miniPlayerSkip(threshold, 0f, threshold, rtl = true))
        assertEquals(MiniSkip.Previous, miniPlayerSkip(-threshold, 0f, threshold, rtl = true))
    }

    @Test
    fun miniPlayerAndArtworkSwipeAgree() {
        listOf(-200f, -64f, 64f, 200f).forEach { x ->
            listOf(false, true).forEach { rtl ->
                assertEquals(artworkSkip(x, 0f, threshold, rtl), miniPlayerSkip(x, 0f, threshold, rtl))
            }
        }
    }

    @Test
    fun shortOrVerticalDragsDoNotSkip() {
        assertEquals(MiniSkip.None, miniPlayerSkip(threshold - 1f, 0f, threshold, rtl = false))
        assertEquals(MiniSkip.None, miniPlayerSkip(80f, 100f, threshold, rtl = false))
        assertEquals(MiniSkip.None, miniPlayerSkip(-80f, 100f, threshold, rtl = true))
    }
}
