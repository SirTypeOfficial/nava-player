// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Pre-written acceptance test for 0.8.5 item q9a (backlog #9). Agents must not edit.
 * Recently played must show the song the owner just started (after [PlayCountTracker.START_MS] of real playback),
 * and replaying the same song (repeat one, or tapping it again) must start a new visit.
 * The Most played threshold (30 s or half the song, see PlayCountTest) is unchanged.
 */
class PlayCountVisitTest {
    @Test
    fun startIsReportedOnceAfterThreeSecondsOfRealPlayback() {
        val tracker = PlayCountTracker { 7L }
        assertEquals(3_000L, PlayCountTracker.START_MS)
        assertNull(tracker.onStarted("song", 5_000, isPlaying = false))
        assertNull(tracker.onStarted("song", 2_999, isPlaying = true))
        assertEquals(7L, tracker.onStarted("song", 3_000, isPlaying = true))
        assertNull(tracker.onStarted("song", 9_000, isPlaying = true))
    }

    @Test
    fun aDifferentSongIsANewVisitForStartAndCount() {
        val tracker = PlayCountTracker { 7L }
        assertEquals(7L, tracker.onStarted("a", 3_000, isPlaying = true))
        assertEquals(7L, tracker.onPosition("a", 30_000, 180_000))
        assertEquals(7L, tracker.onStarted("b", 4_000, isPlaying = true))
        assertEquals(7L, tracker.onPosition("b", 30_000, 180_000))
    }

    @Test
    fun newVisitLetsTheSameSongCountAgain() {
        val tracker = PlayCountTracker { 7L }
        assertEquals(7L, tracker.onStarted("loop", 3_000, isPlaying = true))
        assertEquals(7L, tracker.onPosition("loop", 30_000, 180_000))
        assertNull(tracker.onPosition("loop", 31_000, 180_000))
        tracker.newVisit()
        assertEquals(7L, tracker.onStarted("loop", 3_500, isPlaying = true))
        assertEquals(7L, tracker.onPosition("loop", 30_000, 180_000))
    }

    @Test
    fun startAndCountAreIndependentInOneVisit() {
        val tracker = PlayCountTracker { 7L }
        // a resumed song can pass both thresholds in the first sample
        assertEquals(7L, tracker.onPosition("resume", 60_000, 180_000))
        assertEquals(7L, tracker.onStarted("resume", 60_000, isPlaying = true))
        assertNull(tracker.onStarted("resume", 61_000, isPlaying = true))
    }

    @Test
    fun hostileIdsAreJustKeys() {
        val tracker = PlayCountTracker { 7L }
        val weird = "\u0000\u202e" + "x".repeat(10_000)
        assertEquals(7L, tracker.onStarted(weird, 3_000, isPlaying = true))
        assertEquals(7L, tracker.onStarted("", 3_000, isPlaying = true))
    }
}
