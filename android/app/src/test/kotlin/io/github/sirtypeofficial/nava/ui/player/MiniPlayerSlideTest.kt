// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pre-written acceptance test for 0.8.5 item m5 (owner backlog #5). Agents must not edit.
 * The song row slides out in the drag direction and the new song (with its own cover) enters from the other side.
 */
class MiniPlayerSlideTest {
    @Test
    fun nextLeavesInTheDragDirectionAndEntersFromTheOtherSide() {
        // LTR: next = drag left, so the old song leaves to the left (-width) and the new one enters from the right
        assertEquals(-300f, miniSlideOut(MiniSkip.Next, 300f, rtl = false))
        assertEquals(300f, miniSlideIn(MiniSkip.Next, 300f, rtl = false))
        assertEquals(300f, miniSlideOut(MiniSkip.Previous, 300f, rtl = false))
        assertEquals(-300f, miniSlideIn(MiniSkip.Previous, 300f, rtl = false))
    }

    @Test
    fun rtlMirrorsTheSlide() {
        assertEquals(300f, miniSlideOut(MiniSkip.Next, 300f, rtl = true))
        assertEquals(-300f, miniSlideIn(MiniSkip.Next, 300f, rtl = true))
    }

    @Test
    fun noSkipMeansNoSlide() {
        assertEquals(0f, miniSlideOut(MiniSkip.None, 300f, rtl = false))
        assertEquals(0f, miniSlideIn(MiniSkip.None, 300f, rtl = true))
    }
}
