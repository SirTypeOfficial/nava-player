// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class ProgressiveScanTest {
    @Test
    fun firstPageIsCommittedBeforeTheScanFinishes() = runBlocking {
        var finished = false
        var firstPageWhileRunning = false
        val seen = mutableListOf<Int>()
        commitPages((1..400).toList(), pageSize = 150) { _, committed, _ ->
            seen += committed
            if (committed == 150) firstPageWhileRunning = !finished
        }
        finished = true
        assertEquals(listOf(150, 300, 400), seen)
        assertTrue(firstPageWhileRunning)
    }

    @Test
    fun cancellationStopsTheNextPage() = runBlocking {
        var committed = 0
        val stopped = runCatching {
            commitPages((1..1_000).toList(), pageSize = 100) { _, done, _ ->
                committed = done
                if (done == 100) throw CancellationException("stop")
            }
        }
        assertTrue(stopped.exceptionOrNull() is CancellationException)
        assertEquals(100, committed)
    }

    @Test
    fun unchangedFingerprintSkipsTheTagReadAndANewFileDoesNot() {
        val known = mapOf(
            1L to TagCandidate(1, "/Music/a.mp3", 100, 5, tagged = true),
            2L to TagCandidate(2, "/Music/b.mp3", 100, 5, tagged = false),
        )
        val incoming = listOf(
            TagCandidate(1, "/Music/a.mp3", 100, 5, tagged = true),
            TagCandidate(2, "/Music/b.mp3", 100, 5, tagged = false),
            TagCandidate(3, "/Music/c.mp3", 100, 5, tagged = false),
            TagCandidate(1, "/Music/a-moved.mp3", 100, 5, tagged = true),
        )
        val needed = tagReadsNeeded(known, incoming)
        assertEquals(listOf(2L, 3L, 1L), needed)
        assertFalse(fingerprintUnchanged("/Music/a.mp3", 100, 5, "/Music/a.mp3", 100, 9))
        assertTrue(fingerprintUnchanged("", 100, 5, "/Music/a.mp3", 100, 5))
    }

    @Test
    fun observerPulsesDoNotScheduleAnUnboundedRescan() {
        assertEquals(1, scansForObserverPulses(0))
        assertEquals(2, scansForObserverPulses(1))
        assertEquals(2, scansForObserverPulses(20))
    }
}
