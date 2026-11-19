// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import kotlin.test.Test
import kotlin.test.assertEquals

/** Pre-written acceptance test for item s1. Agents must not edit this file. */
class SearchPicksTest {
    @Test
    fun newestPickComesFirstWithoutDuplicates() {
        var list = emptyList<String>()
        list = SearchPicks.remember(list, "ms:1")
        list = SearchPicks.remember(list, "ms:2")
        list = SearchPicks.remember(list, "ms:1")
        assertEquals(listOf("ms:1", "ms:2"), list)
    }

    @Test
    fun blankIdsAreIgnoredAndIdsAreTrimmed() {
        assertEquals(emptyList(), SearchPicks.remember(emptyList(), "   "))
        assertEquals(listOf("ms:3"), SearchPicks.remember(emptyList(), " ms:3 "))
    }

    @Test
    fun listIsCappedAtTheLimit() {
        var list = emptyList<String>()
        for (i in 1..60) list = SearchPicks.remember(list, "ms:$i")
        assertEquals(SearchPicks.LIMIT, list.size)
        assertEquals(50, SearchPicks.LIMIT)
        assertEquals("ms:60", list.first())
        assertEquals("ms:11", list.last())
        assertEquals(listOf("ms:3", "ms:2"), SearchPicks.remember(listOf("ms:2", "ms:1"), "ms:3", limit = 2))
    }

    @Test
    fun removeDropsOnlyThatId() {
        assertEquals(listOf("ms:1", "ms:3"), SearchPicks.remove(listOf("ms:1", "ms:2", "ms:3"), "ms:2"))
        assertEquals(listOf("ms:1"), SearchPicks.remove(listOf("ms:1"), "ms:9"))
    }
}
