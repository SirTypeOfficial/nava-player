// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import io.github.sirtypeofficial.nava.model.CopyId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QueueAdvanceTest {
    @Test
    fun autoplayOffStopsWhenTheContextEnds() {
        val stopped = decideTrackEnd(1, 1, RepeatMode.Off, autoplay = false, stopAtEnd = false, skipping = false)
        assertEquals(QueueEndKind.Stop, stopped.kind)
        assertEquals(1, stopped.index)
        assertFalse(stopped.clearStopAtEnd)
        assertEquals(
            GaplessSuccessor.None,
            gaplessSuccessor(1, 1, RepeatMode.Off, autoplay = false, stopAtEnd = false),
        )
    }

    @Test
    fun autoplayOnAsksForNextUpAndDoesNotInventAnId() {
        val fill = decideTrackEnd(1, 1, RepeatMode.Off, autoplay = true, stopAtEnd = false, skipping = false)
        assertEquals(QueueEndKind.FillNextUp, fill.kind)
        assertFalse(fill.clearStopAtEnd)
        assertEquals(
            GaplessSuccessor.NextUp,
            gaplessSuccessor(1, 1, RepeatMode.Off, autoplay = true, stopAtEnd = false),
        )
    }

    @Test
    fun stopAtEndFiresOnceAndBeatsRepeatAll() {
        val fired = decideTrackEnd(2, 2, RepeatMode.All, autoplay = true, stopAtEnd = true, skipping = false)
        assertEquals(QueueEndKind.Stop, fired.kind)
        assertTrue(fired.clearStopAtEnd)
        assertEquals(
            GaplessSuccessor.None,
            gaplessSuccessor(2, 2, RepeatMode.All, autoplay = true, stopAtEnd = true),
        )
        val after = decideTrackEnd(2, 2, RepeatMode.All, autoplay = true, stopAtEnd = false, skipping = false)
        assertEquals(QueueEndKind.Wrap, after.kind)
        assertEquals(0, after.index)
        assertEquals(
            GaplessSuccessor.Index(0),
            gaplessSuccessor(2, 2, RepeatMode.All, autoplay = true, stopAtEnd = false),
        )
    }

    @Test
    fun stopAtEndStillPlaysItemsBeforeTheLast() {
        val next = decideTrackEnd(0, 2, RepeatMode.Off, autoplay = false, stopAtEnd = true, skipping = false)
        assertEquals(QueueEndKind.Advance, next.kind)
        assertEquals(1, next.index)
        assertFalse(next.clearStopAtEnd)
        assertEquals(
            GaplessSuccessor.Index(1),
            gaplessSuccessor(0, 2, RepeatMode.Off, autoplay = false, stopAtEnd = true),
        )
    }

    @Test
    fun repeatOneDoesNotPrepareADifferentItem() {
        val stay = decideTrackEnd(0, 2, RepeatMode.One, autoplay = true, stopAtEnd = true, skipping = false)
        assertEquals(QueueEndKind.RepeatCurrent, stay.kind)
        assertFalse(stay.clearStopAtEnd)
        assertEquals(GaplessSuccessor.None, gaplessSuccessor(0, 2, RepeatMode.One, autoplay = true, stopAtEnd = false))
        val skip = decideTrackEnd(0, 2, RepeatMode.One, autoplay = true, stopAtEnd = false, skipping = true)
        assertEquals(QueueEndKind.Advance, skip.kind)
    }

    @Test
    fun clearKeepsTheCurrentTrackAndTheUserZone() {
        val entries = listOf(
            entry("a", QueueOrigin.Context),
            entry("z", QueueOrigin.UserQueue),
            entry("b", QueueOrigin.Context),
            entry("c", QueueOrigin.Context),
        )
        val kept = withoutUpcomingContext(entries, 0)
        assertEquals(listOf("a", "z"), kept.map { it.copyId.value })
        assertEquals(QueueOrigin.Context, kept.first().origin)
    }

    @Test
    fun saveUsesTheContextNameAndTheVisibleUpcomingOrder() {
        val entries = listOf(
            entry("a", QueueOrigin.Context),
            entry("z", QueueOrigin.UserQueue),
            entry("y", QueueOrigin.UserQueue),
            entry("b", QueueOrigin.Context),
        )
        val draft = queuePlaylistDraft("Night Drive", "Queue", entries, 0)
        assertEquals("Night Drive", draft?.name)
        assertEquals(listOf("z", "y", "b"), draft?.copyIds?.map { it.value })
        assertNull(queuePlaylistDraft("Night Drive", "Queue", entries, 3))
        assertEquals("Queue", queuePlaylistDraft("  ", "Queue", entries, 0)?.name)
    }

    private fun entry(id: String, origin: QueueOrigin) = QueueEntry(id, CopyId(id), origin)
}
