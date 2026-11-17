// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import io.github.sirtypeofficial.nava.model.CopyId
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QueueManagerTest {
    @Test
    fun playStartsAtTheRequestedIndex() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B", "C"), 1, null, false))
        assertEquals(ids("A", "B", "C"), copies(queue))
        assertEquals(1, queue.snapshot.value.currentIndex)
    }

    @Test
    fun playReplacesThePreviousQueue() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B"), 0, null, false))
        queue.play(PlayRequest(ids("D"), 0, null, false))
        assertEquals(ids("D"), copies(queue))
    }

    @Test
    fun playNextThenAddToQueueBuildsTheUserZone() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B", "C"), 0, null, false))
        queue.playNext(CopyId("Z"))
        assertEquals(QueueOrigin.UserQueue, queue.snapshot.value.entries[1].origin)
        queue.addToQueue(CopyId("Y"))
        assertEquals(ids("A", "Z", "Y", "B", "C"), copies(queue))
        assertEquals(QueueOrigin.UserQueue, queue.snapshot.value.entries[2].origin)
    }

    @Test
    fun shuffleKeepsTheUserZoneAheadOfContext() {
        val queue = DefaultQueueManager(Random(1))
        queue.play(PlayRequest(ids("A", "B", "C"), 0, null, false))
        queue.playNext(CopyId("Z"))
        queue.addToQueue(CopyId("Y"))
        queue.setShuffle(true)
        val values = copies(queue).map { it.value }
        assertEquals("A", values[0])
        assertEquals(listOf("Z", "Y"), values.subList(1, 3))
        assertEquals(setOf("B", "C"), values.drop(3).toSet())
        queue.setShuffle(false)
        assertEquals(ids("A", "Z", "Y", "B", "C"), copies(queue))
    }

    @Test
    fun repeatOneStaysOnTheCurrentIndex() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B"), 0, null, false))
        queue.cycleRepeat()
        queue.cycleRepeat()
        queue.onTrackEnded()
        assertEquals(RepeatMode.One, queue.snapshot.value.repeat)
        assertEquals(0, queue.snapshot.value.currentIndex)
    }

    @Test
    fun repeatOffAtTheLastItemDoesNotAdvance() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B"), 1, null, false))
        queue.onTrackEnded()
        assertEquals(1, queue.snapshot.value.currentIndex)
        assertNull(queue.skipNext())
        assertEquals(1, queue.snapshot.value.currentIndex)
    }

    @Test
    fun repeatAllWrapsToTheFirstItem() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B", "C"), 2, null, false))
        queue.cycleRepeat()
        queue.onTrackEnded()
        assertEquals(0, queue.snapshot.value.currentIndex)
    }

    @Test
    fun previousRestartsWhenPastThreeSeconds() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B"), 1, null, false))
        assertEquals(1, queue.skipPrevious(4_000))
        assertEquals(1, queue.snapshot.value.currentIndex)
    }

    @Test
    fun previousMovesBackWhenInsideThreeSeconds() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B", "C"), 2, null, false))
        assertEquals(1, queue.skipPrevious(1_000))
    }

    @Test
    fun previousAtTheFirstItemRestarts() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B"), 0, null, false))
        assertEquals(0, queue.skipPrevious(500))
        assertEquals(0, queue.snapshot.value.currentIndex)
    }

    @Test
    fun removeCurrentSelectsTheNextItem() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B", "C"), 1, null, false))
        queue.removeAt(1)
        assertEquals(ids("A", "C"), copies(queue))
        assertEquals(CopyId("C"), queue.snapshot.value.entries[queue.snapshot.value.currentIndex].copyId)
    }

    @Test
    fun removeLastRemainingClearsTheQueue() {
        val queue = queue()
        queue.play(PlayRequest(ids("A"), 0, null, false))
        queue.removeAt(0)
        assertTrue(queue.snapshot.value.entries.isEmpty())
        assertEquals(-1, queue.snapshot.value.currentIndex)
    }

    @Test
    fun seededShuffleOfFourContextItems() {
        val items = mutableListOf("a", "b", "c", "d")
        fisherYates(items, Random(1))
        assertEquals(independentFisherYates(listOf("a", "b", "c", "d"), 1), items)
        val queue = DefaultQueueManager(Random(1))
        queue.play(PlayRequest(ids("a", "b", "c", "d"), 0, null, true))
        val expectedTail = independentFisherYates(listOf("b", "c", "d"), 1)
        assertEquals(listOf("a") + expectedTail, copies(queue).map { it.value })
    }

    @Test
    fun restoreDoesNotShuffleAgain() {
        val original = DefaultQueueManager(Random(1))
        original.play(PlayRequest(ids("A", "B", "C", "D"), 0, "Songs", true))
        val saved = original.snapshot.value
        val restored = DefaultQueueManager(ThrowingRandom())
        restored.restore(saved)
        assertEquals(saved.entries.map { it.copyId }, restored.snapshot.value.entries.map { it.copyId })
        assertTrue(restored.snapshot.value.shuffle)
    }

    @Test
    fun restoreNearTheEndAdvances() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B"), 0, null, false))
        queue.restore(queue.snapshot.value)
        val position = queue.openingPosition(179_000, 180_000)
        assertEquals(0L, position)
        assertEquals(1, queue.snapshot.value.currentIndex)
    }

    @Test
    fun listenThresholdEmitsOncePerVisit() {
        val queue = queue()
        queue.play(PlayRequest(ids("A"), 0, null, false))
        assertFalse(queue.noteAudiblePosition(29_999, 180_000))
        assertTrue(queue.noteAudiblePosition(30_000, 180_000))
        assertFalse(queue.noteAudiblePosition(31_000, 180_000))
        assertFalse(queue.noteAudiblePosition(29_000, 180_000))
    }

    @Test
    fun autoplayOffStopsAtTheEndOfTheContext() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B"), 1, "Album", false))
        queue.setAutoplay(false)
        val ended = queue.onTrackEnded()
        assertEquals(QueueEndKind.Stop, ended.kind)
        assertEquals(1, queue.snapshot.value.currentIndex)
        assertFalse(ended.clearStopAtEnd)
    }

    @Test
    fun autoplayOnReportsFillNextUpWithoutLeavingTheLastItem() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B"), 1, "Album", false))
        val ended = queue.onTrackEnded()
        assertEquals(QueueEndKind.FillNextUp, ended.kind)
        assertEquals(1, queue.snapshot.value.currentIndex)
        assertTrue(queue.snapshot.value.autoplay)
    }

    @Test
    fun stopAtEndFiresOnceThenRepeatCanWrap() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B"), 1, "Album", false))
        queue.cycleRepeat()
        queue.setStopAtEnd(true)
        val fired = queue.onTrackEnded()
        assertEquals(QueueEndKind.Stop, fired.kind)
        assertTrue(fired.clearStopAtEnd)
        assertEquals(1, queue.snapshot.value.currentIndex)
        assertFalse(queue.snapshot.value.stopAtEnd)
        val wrapped = queue.onTrackEnded()
        assertEquals(QueueEndKind.Wrap, wrapped.kind)
        assertEquals(0, queue.snapshot.value.currentIndex)
    }

    @Test
    fun clearUpcomingContextKeepsTheCurrentTrack() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B", "C"), 0, "Album", false))
        queue.playNext(CopyId("Z"))
        queue.clearUpcomingContext()
        assertEquals(ids("A", "Z"), copies(queue))
        assertEquals(0, queue.snapshot.value.currentIndex)
        assertEquals(QueueOrigin.Context, queue.snapshot.value.entries.first().origin)
    }

    @Test
    fun saveDraftFollowsUpcomingOrder() {
        val queue = queue()
        queue.play(PlayRequest(ids("A", "B", "C"), 0, "Night Drive", false))
        queue.playNext(CopyId("Z"))
        queue.addToQueue(CopyId("Y"))
        val draft = queuePlaylistDraft("Night Drive", "Queue", queue.snapshot.value.entries, 0)
        assertEquals(listOf("Z", "Y", "B", "C"), draft?.copyIds?.map { it.value })
        assertEquals(draft?.copyIds, queue.upcomingCopyIds())
    }

    @Test
    fun skipBudgetPausesAfterTheQueueIsExhausted() {
        assertEquals(SkipDecision.Skip, SkipBudget.recordFailure(0, 4))
        assertEquals(SkipDecision.Skip, SkipBudget.recordFailure(2, 4))
        assertEquals(SkipDecision.Pause, SkipBudget.recordFailure(3, 4))
        assertEquals(SkipDecision.Pause, SkipBudget.recordFailure(0, 1))
    }
}

private fun queue() = DefaultQueueManager(Random(1))

private fun ids(vararg values: String) = values.map(::CopyId)

private fun copies(queue: DefaultQueueManager) = queue.snapshot.value.entries.map { it.copyId }

private class ThrowingRandom : Random() {
    override fun nextBits(bitCount: Int): Int = error("shuffle ran during restore")
}

/**
 * Independent Fisher-Yates so the production shuffle cannot satisfy the test by sorting.
 * The generator matches kotlin.random.Random(seed) (XorWow, 64-value warmup).
 */
private fun independentFisherYates(source: List<String>, seed: Int): List<String> {
    val items = source.toMutableList()
    val random = XorWow(seed, seed shr 31)
    for (index in items.lastIndex downTo 1) {
        val swap = random.nextInt(index + 1)
        val tmp = items[index]
        items[index] = items[swap]
        items[swap] = tmp
    }
    return items
}

private class XorWow(seed1: Int, seed2: Int) {
    private var x = seed1
    private var y = seed2
    private var z = 0
    private var w = 0
    private var v = seed1.inv()
    private var addend = (seed1 shl 10) xor (seed2 ushr 4)

    init {
        repeat(64) { nextInt() }
    }

    fun nextInt(until: Int): Int {
        val n = until
        val rnd = if (n and -n == n) {
            nextBits(31 - n.countLeadingZeroBits())
        } else {
            var drawn: Int
            do {
                val bits = nextInt().ushr(1)
                drawn = bits % n
            } while (bits - drawn + (n - 1) < 0)
            drawn
        }
        return rnd
    }

    private fun nextBits(bitCount: Int): Int = nextInt().ushr(32 - bitCount) and (-bitCount).shr(31)

    private fun nextInt(): Int {
        var t = x
        t = t xor (t ushr 2)
        x = y
        y = z
        z = w
        val v0 = v
        w = v0
        t = (t xor (t shl 1)) xor v0 xor (v0 shl 4)
        v = t
        addend += 362437
        return t + addend
    }
}
