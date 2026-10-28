// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

internal fun reorderTarget(from: Int, to: Int, size: Int): Int? {
    if (size < 2 || from !in 0 until size) return null
    val clamped = to.coerceIn(0, size - 1)
    return clamped.takeUnless { it == from }
}

internal fun dragStep(offsetPx: Float, rowHeightPx: Float): Int {
    if (rowHeightPx <= 0f) return 0
    return (offsetPx / rowHeightPx).toInt()
}

/**
 * Pixels per second while a drag sits in the top or bottom edge zone.
 * Negative scrolls toward the start. Zero when the pointer is outside the zone.
 */
internal fun edgeAutoScrollSpeed(
    pointerOffsetPx: Float,
    viewportPx: Float,
    edgeZonePx: Float,
    maxSpeedPxPerSec: Float,
): Float {
    if (viewportPx <= 0f || edgeZonePx <= 0f || maxSpeedPxPerSec <= 0f) return 0f
    val zone = edgeZonePx.coerceAtMost(viewportPx / 2f)
    val topDepth = zone - pointerOffsetPx
    if (topDepth > 0f) return -maxSpeedPxPerSec * (topDepth / zone).coerceIn(0f, 1f)
    val bottomDepth = pointerOffsetPx - (viewportPx - zone)
    if (bottomDepth > 0f) return maxSpeedPxPerSec * (bottomDepth / zone).coerceIn(0f, 1f)
    return 0f
}
