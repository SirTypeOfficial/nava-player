// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeJumpLayoutTest {
    @Test
    fun pairsFillRowsAndTheOddTileSpans() {
        assertEquals(emptyList<IntRange>(), jumpBackPairs(0))
        assertEquals(listOf(0..0), jumpBackPairs(1))
        assertEquals(listOf(0..1), jumpBackPairs(2))
        assertEquals(listOf(0..1, 2..2), jumpBackPairs(3))
        assertEquals(listOf(0..1, 2..3, 4..5, 6..7), jumpBackPairs(9))
        assertEquals(listOf(0..1, 2..3), jumpBackPairs(5, limit = 4))
    }
}
