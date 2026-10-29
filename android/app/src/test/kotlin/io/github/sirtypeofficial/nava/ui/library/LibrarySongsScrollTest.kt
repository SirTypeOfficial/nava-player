// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import org.junit.Assert.assertEquals
import org.junit.Test

class LibrarySongsScrollTest {
    @Test
    fun changingSortOrFilterResetsToIndexZero() {
        var index = 4
        var first = true
        fun onSortOrFilter() {
            val target = songListTargetIndex(first)
            if (target != null) index = target
            first = false
        }
        onSortOrFilter()
        assertEquals(4, index)
        onSortOrFilter()
        assertEquals(0, index)
    }
}
