// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Collapsing list header. Heights are tokens: 168dp expanded, 64dp bar, 16dp parallax cap, 40dp play glyph.
 * Touch targets stay on [NavaSpacingScale.touch].
 */
data class NavaHeaderMetrics(
    val expanded: Dp,
    val collapsed: Dp,
    val parallax: Dp,
    val playVisual: Dp,
)

fun navaHeaderMetrics(): NavaHeaderMetrics = NavaHeaderMetrics(
    expanded = 168.dp,
    collapsed = 64.dp,
    parallax = 16.dp,
    playVisual = 40.dp,
)

/**
 * 0 when the header is fully expanded, 1 when [scrollOffsetPx] has covered the range
 * from [expandedPx] down to [collapsedPx].
 */
fun headerCollapseFraction(scrollOffsetPx: Float, expandedPx: Float, collapsedPx: Float): Float {
    val range = expandedPx - collapsedPx
    if (range <= 0f) return 0f
    return (scrollOffsetPx / range).coerceIn(0f, 1f)
}

/** Fraction when the caller already subtracted the collapsed height from the expanded height. */
fun headerCollapseFraction(scrollOffsetPx: Float, rangePx: Float): Float =
    headerCollapseFraction(scrollOffsetPx, rangePx, 0f)

/**
 * How far the first lazy item has scrolled, clamped to the collapse range.
 * Once the header item has left the viewport the header is fully collapsed.
 */
fun headerScrollOffsetPx(firstVisibleItemIndex: Int, firstVisibleItemScrollOffset: Int, rangePx: Float): Float {
    if (rangePx <= 0f) return 0f
    if (firstVisibleItemIndex > 0) return rangePx
    return firstVisibleItemScrollOffset.toFloat().coerceIn(0f, rangePx)
}

/** Artwork lag. 0 when motion is reduced. Never more than [maxParallaxPx]. */
fun headerParallaxPx(fraction: Float, maxParallaxPx: Float, reduceMotion: Boolean): Float {
    if (reduceMotion || maxParallaxPx <= 0f) return 0f
    return fraction.coerceIn(0f, 1f) * maxParallaxPx
}

fun expandedTitleAlpha(fraction: Float): Float = (1f - fraction.coerceIn(0f, 1f))

fun collapsedTitleAlpha(fraction: Float): Float = fraction.coerceIn(0f, 1f)
