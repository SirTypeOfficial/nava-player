// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import kotlin.math.abs

enum class MiniSkip { Next, Previous, None }

/**
 * Horizontal drag in screen pixels. Positive [totalX] is to the right.
 * Dragging toward the layout start skips to the next song; toward the end skips to previous.
 * RTL mirrors this: in RTL, start is on the right, so dragging right (positive) skips next.
 * A vertical drag that is larger than the horizontal one does not skip.
 */
fun miniPlayerSkip(totalX: Float, totalY: Float, threshold: Float, rtl: Boolean): MiniSkip {
    if (abs(totalX) < threshold || abs(totalY) > abs(totalX)) return MiniSkip.None
    val toNext = if (rtl) totalX > 0f else totalX < 0f
    return if (toNext) MiniSkip.Next else MiniSkip.Previous
}

/** Where the old song row goes after a skip (px). Next leaves in the drag direction. */
fun miniSlideOut(skip: MiniSkip, width: Float, rtl: Boolean): Float = when (skip) {
    MiniSkip.None -> 0f
    MiniSkip.Next -> if (rtl) width else -width
    MiniSkip.Previous -> if (rtl) -width else width
}

/** Where the new song row starts before it slides to 0. */
fun miniSlideIn(skip: MiniSkip, width: Float, rtl: Boolean): Float = when (skip) {
    MiniSkip.None -> 0f
    else -> -miniSlideOut(skip, width, rtl)
}
