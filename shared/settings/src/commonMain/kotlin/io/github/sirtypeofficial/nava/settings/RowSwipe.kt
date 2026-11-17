// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import kotlin.math.abs

/** Action revealed by a song-row swipe. Stored per layout edge. */
enum class RowSwipeAction {
    None,
    Like,
    AddToQueue,
    PlayNext,
    Hide,
    ;

    fun storageKey(): String = when (this) {
        None -> "none"
        Like -> "like"
        AddToQueue -> "queue"
        PlayNext -> "next"
        Hide -> "hide"
    }
}

fun rowSwipeActionOf(value: String?, fallback: RowSwipeAction): RowSwipeAction = when (value) {
    "none" -> RowSwipeAction.None
    "like" -> RowSwipeAction.Like
    "queue" -> RowSwipeAction.AddToQueue
    "next" -> RowSwipeAction.PlayNext
    "hide" -> RowSwipeAction.Hide
    else -> fallback
}

data class RowSwipeSettings(
    val towardEnd: RowSwipeAction = RowSwipeAction.Like,
    val towardStart: RowSwipeAction = RowSwipeAction.AddToQueue,
)

enum class PhysicalSwipe { Left, Right }

/** Fraction of the row width that commits a swipe and ticks the haptic. */
const val SWIPE_FRACTION = 0.4f

/**
 * Layout end is the right edge in left-to-right and the left edge in right-to-left.
 * The stored action follows that edge, so the physical direction mirrors.
 */
fun actionForPhysicalSwipe(
    physical: PhysicalSwipe,
    rtl: Boolean,
    settings: RowSwipeSettings,
): RowSwipeAction {
    val towardEnd = if (rtl) physical == PhysicalSwipe.Left else physical == PhysicalSwipe.Right
    return if (towardEnd) settings.towardEnd else settings.towardStart
}

fun swipeActionForOffset(
    offsetPx: Float,
    widthPx: Float,
    rtl: Boolean,
    settings: RowSwipeSettings,
    thresholdFraction: Float = SWIPE_FRACTION,
): RowSwipeAction? {
    if (widthPx <= 0f) return null
    val fraction = offsetPx / widthPx
    if (abs(fraction) < thresholdFraction) return null
    val physical = if (fraction > 0f) PhysicalSwipe.Right else PhysicalSwipe.Left
    val action = actionForPhysicalSwipe(physical, rtl, settings)
    return action.takeIf { it != RowSwipeAction.None }
}

fun swipeThresholdCrossed(
    previousAbsFraction: Float,
    nextAbsFraction: Float,
    threshold: Float = SWIPE_FRACTION,
): Boolean = previousAbsFraction < threshold && nextAbsFraction >= threshold

/** Positive offset is physical right. A None action on that edge cannot move. */
fun clampedSwipeOffset(offsetPx: Float, rtl: Boolean, settings: RowSwipeSettings): Float {
    val rightIsEnd = !rtl
    val blockPositive = if (rightIsEnd) settings.towardEnd == RowSwipeAction.None else settings.towardStart == RowSwipeAction.None
    val blockNegative = if (rightIsEnd) settings.towardStart == RowSwipeAction.None else settings.towardEnd == RowSwipeAction.None
    return when {
        blockPositive && offsetPx > 0f -> 0f
        blockNegative && offsetPx < 0f -> 0f
        else -> offsetPx
    }
}

/** Reorder mode and the queue keep their own gestures. */
fun songSwipeGesturesEnabled(reorderMode: Boolean, inQueue: Boolean): Boolean = !reorderMode && !inQueue

fun rowSwipeActive(settings: RowSwipeSettings): Boolean =
    settings.towardEnd != RowSwipeAction.None || settings.towardStart != RowSwipeAction.None

fun accessibilitySwipeActions(settings: RowSwipeSettings): List<RowSwipeAction> =
    listOf(settings.towardEnd, settings.towardStart)
        .filter { it != RowSwipeAction.None }
        .distinct()

/** Off stores 0. On keeps a 1–12 second fade, or 6 when the fade was off. */
fun crossfadeSecondsFor(enabled: Boolean, current: Int): Int =
    if (!enabled) 0 else if (current in 1..12) current else 6
