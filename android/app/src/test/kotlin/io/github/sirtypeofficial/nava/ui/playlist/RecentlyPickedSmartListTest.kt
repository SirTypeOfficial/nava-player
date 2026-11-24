// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import io.github.sirtypeofficial.nava.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Pre-written acceptance test for 0.8.5 item r6b (owner backlog #6). Agents must not edit. */
class RecentlyPickedSmartListTest {
    @Test
    fun recentlyPickedIsItsOwnSmartListWithItsOwnRoute() {
        assertEquals("recently_picked", SmartList.RecentlyPicked.route)
        assertEquals(SmartList.RecentlyPicked, SmartList.fromRoute("recently_picked"))
    }

    @Test
    fun itReusesTheSearchTitleAndHasItsOwnEmptyText() {
        assertEquals(R.string.search_recently_picked, SmartList.RecentlyPicked.titleRes())
        assertEquals(R.string.empty_picked_title, SmartList.RecentlyPicked.emptyTitleRes())
        assertEquals(R.string.empty_picked_body, SmartList.RecentlyPicked.emptyBodyRes())
        assertNotEquals(SmartList.RecentlyPlayed.titleRes(), SmartList.RecentlyPicked.titleRes())
    }
}
