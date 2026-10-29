// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import kotlin.math.abs

enum class MiniSkip { Next, Previous, None }

/**
 * Horizontal drag in screen pixels. Positive [totalX] is to the right.
 * Toward the layout end skips forward; toward the start skips back. RTL flips end and start.
 * A vertical drag that is larger than the horizontal one does not skip.
 */
fun miniPlayerSkip(totalX: Float, totalY: Float, threshold: Float, rtl: Boolean): MiniSkip {
    if (abs(totalX) < threshold || abs(totalY) > abs(totalX)) return MiniSkip.None
    val towardEnd = if (rtl) totalX < 0f else totalX > 0f
    return if (towardEnd) MiniSkip.Next else MiniSkip.Previous
}
