// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class MiniPlayerSkipTest {
    private val threshold = 64f

    @Test
    fun swipeTowardEndSkipsNextAndStartSkipsPrevious() {
        assertEquals(MiniSkip.Next, miniPlayerSkip(threshold, 0f, threshold, rtl = false))
        assertEquals(MiniSkip.Previous, miniPlayerSkip(-threshold, 0f, threshold, rtl = false))
        assertEquals(MiniSkip.Next, miniPlayerSkip(-threshold, 0f, threshold, rtl = true))
        assertEquals(MiniSkip.Previous, miniPlayerSkip(threshold, 0f, threshold, rtl = true))
    }

    @Test
    fun shortOrVerticalDragsDoNotSkip() {
        assertEquals(MiniSkip.None, miniPlayerSkip(threshold - 1f, 0f, threshold, rtl = false))
        assertEquals(MiniSkip.None, miniPlayerSkip(80f, 100f, threshold, rtl = false))
        assertEquals(MiniSkip.None, miniPlayerSkip(-80f, 100f, threshold, rtl = true))
    }
}