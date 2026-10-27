// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlayCountTest {
    @Test
    fun underThresholdDoesNotCount() {
        val tracker = PlayCountTracker { 42L }
        assertNull(tracker.onPosition("song", 29_999, 180_000))
        assertNull(tracker.onPosition("song", 60_000, 0))
        assertNull(tracker.onPosition("song", 60_000, -1))
    }

    @Test
    fun thirtySecondsCountsOnALongFile() {
        val tracker = PlayCountTracker { 42L }
        assertEquals(42L, tracker.onPosition("song", 30_000, 180_000))
    }

    @Test
    fun halfOfAShortFileCounts() {
        val tracker = PlayCountTracker { 42L }
        assertNull(tracker.onPosition("short", 4_999, 10_000))
        assertEquals(42L, tracker.onPosition("short", 5_000, 10_000))
    }

    @Test
    fun sameVisitCountsOnce() {
        val tracker = PlayCountTracker { 42L }
        assertEquals(42L, tracker.onPosition("song", 30_000, 180_000))
        assertNull(tracker.onPosition("song", 90_000, 180_000))
        assertNull(tracker.onPosition("song", 31_000, 180_000))
    }
}
