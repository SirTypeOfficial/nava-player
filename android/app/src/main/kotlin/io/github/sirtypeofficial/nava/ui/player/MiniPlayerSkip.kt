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

/**
 * How far a drag may move the art. A direction with no neighbor only peeks, so the current cover
 * stays in the slot. [limit] is the art-slot width in px.
 */
const val MINI_EDGE_PEEK: Float = 0.12f

/** A drag past this fraction of the row width commits the skip. */
const val MINI_COMMIT_FRACTION: Float = 0.30f

/** Commit distance in px. A zero width falls back to 64px so a gesture still has a threshold. */
fun miniCommitPx(widthPx: Float): Float {
    if (widthPx <= 1f) return 64f
    return widthPx * MINI_COMMIT_FRACTION
}

fun miniShownDrag(totalX: Float, limit: Float, allowed: Boolean): Float {
    val cap = if (allowed) limit else limit * MINI_EDGE_PEEK
    return totalX.coerceIn(-cap, cap)
}

/**
 * Extra translation of the incoming cover. The current cover sits at [offset]. The two together
 * fill the art slot for every offset in `-width..width`.
 */
fun miniIncomingBase(offset: Float, width: Float, rtl: Boolean): Float {
    val towardNext = if (offset == 0f) true else if (rtl) offset > 0f else offset < 0f
    val skip = if (towardNext) MiniSkip.Next else MiniSkip.Previous
    return -miniSlideOut(skip, width, rtl)
}
