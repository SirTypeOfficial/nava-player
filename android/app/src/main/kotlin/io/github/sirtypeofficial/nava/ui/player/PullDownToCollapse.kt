// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp

internal class PullDownToCollapse(
    private val thresholdPx: Float,
    private val flingVelocityPx: Float,
    private val onCollapse: () -> Unit,
    private val onOpenQueue: () -> Unit = {},
) : NestedScrollConnection {
    private var pulled = 0f
    private var pulledUp = 0f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (pulledUp > 0f && available.y > 0f) {
            val used = minOf(available.y, pulledUp)
            pulledUp -= used
            return Offset(0f, used)
        }
        if (pulled > 0f && available.y < 0f) {
            val used = if (available.y > -pulled) available.y else -pulled
            pulled += used
            return Offset(0f, used)
        }
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        val isUserInput = when (source) {
            NestedScrollSource.UserInput -> true
            else -> false
        }
        if (isUserInput && available.y > 0f) {
            pulled += available.y
            return Offset(0f, available.y)
        }
        if (isUserInput && available.y < 0f && pulled == 0f) {
            pulledUp += -available.y
            return Offset(0f, available.y)
        }
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val collapse = pulled >= thresholdPx || (pulled > 0f && available.y >= flingVelocityPx)
        val open = pulledUp >= thresholdPx || (pulledUp > 0f && available.y <= -flingVelocityPx)
        pulled = 0f
        pulledUp = 0f
        if (collapse) {
            onCollapse()
            return available
        }
        if (open) {
            onOpenQueue()
            return available
        }
        return Velocity.Zero
    }
}