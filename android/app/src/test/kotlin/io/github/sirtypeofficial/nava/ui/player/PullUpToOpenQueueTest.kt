// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pre-written acceptance test for 0.8.5 item q8 (owner backlog #8). Agents must not edit.
 * On the full player, a swipe UP from the bottom (after the content has reached its end) opens the play queue.
 * The existing swipe-down-to-close behaviour (PullDownToCollapseTest) must not change.
 */
class PullUpToOpenQueueTest {
    private fun connection(onQueue: () -> Unit, onCollapse: () -> Unit = {}) = PullDownToCollapse(
        thresholdPx = 96f,
        flingVelocityPx = 1200f,
        onCollapse = onCollapse,
        onOpenQueue = onQueue,
    )

    @Test
    fun swipeUpPastThresholdOpensTheQueue() = runTest {
        var opened = 0
        val c = connection({ opened++ })
        c.onPostScroll(Offset.Zero, Offset(0f, -120f), NestedScrollSource.UserInput)
        c.onPreFling(Velocity.Zero)
        assertEquals(1, opened)
    }

    @Test
    fun shortSwipeUpWithAFastFlingOpensTheQueue() = runTest {
        var opened = 0
        val c = connection({ opened++ })
        c.onPostScroll(Offset.Zero, Offset(0f, -30f), NestedScrollSource.UserInput)
        c.onPreFling(Velocity(0f, -2000f))
        assertEquals(1, opened)
    }

    @Test
    fun shortSlowSwipeUpDoesNothing() = runTest {
        var opened = 0
        var collapsed = 0
        val c = connection({ opened++ }, { collapsed++ })
        c.onPostScroll(Offset.Zero, Offset(0f, -30f), NestedScrollSource.UserInput)
        c.onPreFling(Velocity(0f, -100f))
        assertEquals(0, opened)
        assertEquals(0, collapsed)
    }

    @Test
    fun programmaticScrollNeverOpensTheQueue() = runTest {
        var opened = 0
        val c = connection({ opened++ })
        c.onPostScroll(Offset.Zero, Offset(0f, -500f), NestedScrollSource.SideEffect)
        c.onPreFling(Velocity.Zero)
        assertEquals(0, opened)
    }

    @Test
    fun swipeDownStillCollapsesAndDoesNotOpenTheQueue() = runTest {
        var opened = 0
        var collapsed = 0
        val c = connection({ opened++ }, { collapsed++ })
        c.onPostScroll(Offset.Zero, Offset(0f, 120f), NestedScrollSource.UserInput)
        c.onPreFling(Velocity.Zero)
        assertEquals(0, opened)
        assertEquals(1, collapsed)
    }

    @Test
    fun eachGestureStartsFresh() = runTest {
        var opened = 0
        val c = connection({ opened++ })
        c.onPostScroll(Offset.Zero, Offset(0f, -60f), NestedScrollSource.UserInput)
        c.onPreFling(Velocity.Zero)
        c.onPostScroll(Offset.Zero, Offset(0f, -60f), NestedScrollSource.UserInput)
        c.onPreFling(Velocity.Zero)
        assertEquals(0, opened)
    }

    @Test
    fun olderCallersWithoutAQueueCallbackStillCompile() = runTest {
        val c = PullDownToCollapse(96f, 1200f, {})
        c.onPostScroll(Offset.Zero, Offset(0f, -200f), NestedScrollSource.UserInput)
        c.onPreFling(Velocity.Zero)
    }
}
