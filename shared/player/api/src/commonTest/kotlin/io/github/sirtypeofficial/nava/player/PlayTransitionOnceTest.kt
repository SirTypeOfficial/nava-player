// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * PlayCountBridge calls newVisit() on a media-item transition, then sample() from that callback and again from
 * onEvents. Each song is recorded once. The echo must not write a second history entry.
 */
class PlayTransitionOnceTest {
    @Test
    fun autoAdvanceAndSkipRecordEachSongOnce() {
        val tracker = PlayCountTracker { 7L }
        val plays = ArrayList<String>()
        fun sample(id: String, positionMs: Long) {
            tracker.onStarted(id, positionMs, isPlaying = true)?.let { plays += "start:$id" }
            tracker.onPosition(id, positionMs, 180_000)?.let { plays += "play:$id" }
        }
        fun transition(id: String, positionMs: Long) {
            tracker.newVisit()
            sample(id, positionMs)
            sample(id, positionMs)
        }

        sample("a", 3_000)
        sample("a", 30_000)
        sample("a", 31_000)
        transition("b", 0)
        sample("b", 3_000)
        sample("b", 30_000)
        sample("b", 40_000)
        transition("c", 0)
        sample("c", 3_000)
        sample("c", 30_000)

        assertEquals(
            listOf("start:a", "play:a", "start:b", "play:b", "start:c", "play:c"),
            plays,
        )
    }
}
