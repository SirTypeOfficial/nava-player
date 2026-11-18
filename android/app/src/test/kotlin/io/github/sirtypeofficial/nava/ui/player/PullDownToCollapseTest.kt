// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PullDownToCollapseTest {

    @Test
    fun dragDownPastThresholdThenFlingZero_collapses() = runTest {
        var collapsed = false
        val connection = PullDownToCollapse(
            thresholdPx = 96f,
            flingVelocityPx = 1200f,
            onCollapse = { collapsed = true }
        )

        connection.onPostScroll(Offset.Zero, Offset(0f, 120f), NestedScrollSource.UserInput)
        connection.onPreFling(Velocity.Zero)

        assertEquals(true, collapsed)
    }

    @Test
    fun dragDownPartialThenFlingVelocity_collapses() = runTest {
        var collapsed = false
        val connection = PullDownToCollapse(
            thresholdPx = 96f,
            flingVelocityPx = 1200f,
            onCollapse = { collapsed = true }
        )

        connection.onPostScroll(Offset.Zero, Offset(0f, 40f), NestedScrollSource.UserInput)
        connection.onPreFling(Velocity(0f, 2000f))

        assertEquals(true, collapsed)
    }

    @Test
    fun dragDownAndUp_noFling_noCollapse() = runTest {
        var collapsed = false
        val connection = PullDownToCollapse(
            thresholdPx = 96f,
            flingVelocityPx = 1200f,
            onCollapse = { collapsed = true }
        )

        connection.onPostScroll(Offset.Zero, Offset(0f, 40f), NestedScrollSource.UserInput)
        connection.onPostScroll(Offset.Zero, Offset(0f, -40f), NestedScrollSource.UserInput)
        connection.onPreFling(Velocity.Zero)

        assertEquals(false, collapsed)
    }

    @Test
    fun sideEffectSource_downward_notCounted() = runTest {
        var collapsed = false
        val connection = PullDownToCollapse(
            thresholdPx = 96f,
            flingVelocityPx = 1200f,
            onCollapse = { collapsed = true }
        )

        connection.onPostScroll(Offset.Zero, Offset(0f, 200f), NestedScrollSource.SideEffect)
        connection.onPreFling(Velocity.Zero)

        assertEquals(false, collapsed)
    }
}