// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RowSwipeTest {
    private val defaults = RowSwipeSettings()

    @Test
    fun defaultsAreLikeTowardEndAndQueueTowardStart() {
        assertEquals(RowSwipeAction.Like, defaults.towardEnd)
        assertEquals(RowSwipeAction.AddToQueue, defaults.towardStart)
    }

    @Test
    fun leftToRightMapsRightToEndAndLeftToStart() {
        assertEquals(RowSwipeAction.Like, actionForPhysicalSwipe(PhysicalSwipe.Right, rtl = false, defaults))
        assertEquals(RowSwipeAction.AddToQueue, actionForPhysicalSwipe(PhysicalSwipe.Left, rtl = false, defaults))
    }

    @Test
    fun rightToLeftMirrorsThePhysicalDirection() {
        assertEquals(RowSwipeAction.Like, actionForPhysicalSwipe(PhysicalSwipe.Left, rtl = true, defaults))
        assertEquals(RowSwipeAction.AddToQueue, actionForPhysicalSwipe(PhysicalSwipe.Right, rtl = true, defaults))
    }

    @Test
    fun customMappingFollowsTheStoredEdge() {
        val settings = RowSwipeSettings(towardEnd = RowSwipeAction.Hide, towardStart = RowSwipeAction.PlayNext)
        assertEquals(RowSwipeAction.Hide, swipeActionForOffset(50f, 100f, rtl = false, settings))
        assertEquals(RowSwipeAction.PlayNext, swipeActionForOffset(-50f, 100f, rtl = false, settings))
        assertEquals(RowSwipeAction.Hide, swipeActionForOffset(-50f, 100f, rtl = true, settings))
        assertEquals(RowSwipeAction.PlayNext, swipeActionForOffset(50f, 100f, rtl = true, settings))
    }

    @Test
    fun belowTheThresholdAndNoneDoNotCommit() {
        assertNull(swipeActionForOffset(20f, 100f, rtl = false, defaults))
        val blocked = RowSwipeSettings(towardEnd = RowSwipeAction.None, towardStart = RowSwipeAction.Like)
        assertNull(swipeActionForOffset(50f, 100f, rtl = false, blocked))
        assertEquals(RowSwipeAction.Like, swipeActionForOffset(-50f, 100f, rtl = false, blocked))
    }

    @Test
    fun noneEdgeCannotMoveAndReorderOrQueueDisableGestures() {
        val blocked = RowSwipeSettings(towardEnd = RowSwipeAction.None, towardStart = RowSwipeAction.Like)
        assertEquals(0f, clampedSwipeOffset(40f, rtl = false, blocked))
        assertEquals(-12f, clampedSwipeOffset(-12f, rtl = false, blocked))
        assertEquals(0f, clampedSwipeOffset(-8f, rtl = true, blocked))
        assertFalse(songSwipeGesturesEnabled(reorderMode = true, inQueue = false))
        assertFalse(songSwipeGesturesEnabled(reorderMode = false, inQueue = true))
        assertTrue(songSwipeGesturesEnabled(reorderMode = false, inQueue = false))
    }

    @Test
    fun hapticFiresOnceWhenTheThresholdIsCrossed() {
        assertFalse(swipeThresholdCrossed(0.1f, 0.2f))
        assertTrue(swipeThresholdCrossed(0.3f, 0.4f))
        assertFalse(swipeThresholdCrossed(0.5f, 0.8f))
    }

    @Test
    fun accessibilityListsEachConfiguredActionOnce() {
        assertEquals(listOf(RowSwipeAction.Like, RowSwipeAction.AddToQueue), accessibilitySwipeActions(defaults))
        val same = RowSwipeSettings(towardEnd = RowSwipeAction.Hide, towardStart = RowSwipeAction.Hide)
        assertEquals(listOf(RowSwipeAction.Hide), accessibilitySwipeActions(same))
        assertEquals(emptyList(), accessibilitySwipeActions(RowSwipeSettings(RowSwipeAction.None, RowSwipeAction.None)))
    }

    @Test
    fun crossfadeSegmentTurnsOnAtSixSeconds() {
        assertEquals(0, crossfadeSecondsFor(enabled = false, current = 8))
        assertEquals(6, crossfadeSecondsFor(enabled = true, current = 0))
        assertEquals(4, crossfadeSecondsFor(enabled = true, current = 4))
    }

    @Test
    fun unknownStorageFallsBack() {
        assertEquals(RowSwipeAction.Like, rowSwipeActionOf(null, RowSwipeAction.Like))
        assertEquals(RowSwipeAction.Hide, rowSwipeActionOf("hide", RowSwipeAction.Like))
        assertEquals(RowSwipeAction.None, rowSwipeActionOf("none", RowSwipeAction.Like))
    }
}
