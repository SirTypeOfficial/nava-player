// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.designsystem.collapsedTitleAlpha
import io.github.sirtypeofficial.nava.designsystem.expandedTitleAlpha
import io.github.sirtypeofficial.nava.designsystem.headerCollapseFraction
import io.github.sirtypeofficial.nava.designsystem.headerParallaxPx
import io.github.sirtypeofficial.nava.designsystem.headerScrollOffsetPx
import io.github.sirtypeofficial.nava.designsystem.navaHeaderMetrics
import io.github.sirtypeofficial.nava.designsystem.resolveNavaTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Collapse math, parallax, and row-art requests for the shared list page. */
class ListHeaderTest {
    @Test
    fun collapseFractionUsesTheRangeBetweenExpandedAndCollapsed() {
        assertEquals(0f, headerCollapseFraction(0f, 168f, 64f), 0.001f)
        assertEquals(0.5f, headerCollapseFraction(52f, 168f, 64f), 0.001f)
        assertEquals(1f, headerCollapseFraction(104f, 168f, 64f), 0.001f)
        assertEquals(1f, headerCollapseFraction(200f, 168f, 64f), 0.001f)
        assertEquals(0f, headerCollapseFraction(-10f, 168f, 64f), 0.001f)
        assertEquals(0f, headerCollapseFraction(10f, 64f, 64f), 0.001f)
        assertEquals(0f, headerCollapseFraction(10f, 0f), 0.001f)
        assertEquals(0.5f, headerCollapseFraction(50f, 100f), 0.001f)
    }

    @Test
    fun scrollOffsetClampsAndTreatsALaterItemAsFullyCollapsed() {
        assertEquals(0f, headerScrollOffsetPx(0, 0, 100f), 0.001f)
        assertEquals(40f, headerScrollOffsetPx(0, 40, 100f), 0.001f)
        assertEquals(100f, headerScrollOffsetPx(0, 200, 100f), 0.001f)
        assertEquals(100f, headerScrollOffsetPx(1, 0, 100f), 0.001f)
        assertEquals(0f, headerScrollOffsetPx(2, 10, 0f), 0.001f)
    }

    @Test
    fun parallaxStopsWhenMotionIsReduced() {
        assertEquals(0f, headerParallaxPx(1f, 16f, reduceMotion = true), 0.001f)
        assertEquals(16f, headerParallaxPx(1f, 16f, reduceMotion = false), 0.001f)
        assertEquals(8f, headerParallaxPx(0.5f, 16f, reduceMotion = false), 0.001f)
        assertEquals(0f, headerParallaxPx(0f, 16f, reduceMotion = false), 0.001f)
        assertEquals(0f, headerParallaxPx(1f, 0f, reduceMotion = false), 0.001f)
    }

    @Test
    fun titleAlphasCrossfade() {
        assertEquals(1f, expandedTitleAlpha(0f), 0.001f)
        assertEquals(0f, expandedTitleAlpha(1f), 0.001f)
        assertEquals(0.5f, expandedTitleAlpha(0.5f), 0.001f)
        assertEquals(0f, collapsedTitleAlpha(0f), 0.001f)
        assertEquals(1f, collapsedTitleAlpha(1f), 0.001f)
    }

    @Test
    fun contentIndexSkipsTheHeaderItem() {
        assertEquals(1, listContentIndex(0))
        assertEquals(4, listContentIndex(3))
        assertEquals(5, listContentIndex(2, headerItems = 3))
    }

    @Test
    fun rowArtworkRequestIsNullUntilAnIdExists() {
        assertNull(rowArtworkRequest(null, null))
        assertNull(rowArtworkRequest(0L, 0L))
        assertEquals(5L, rowArtworkRequest(5L, null)?.albumId)
        assertEquals(7L, rowArtworkRequest(null, 7L)?.mediaStoreId)
    }

    @Test
    fun headerTokensAreTheCollapsingSizes() {
        val metrics = navaHeaderMetrics()
        assertEquals(168.dp, metrics.expanded)
        assertEquals(64.dp, metrics.collapsed)
        assertEquals(16.dp, metrics.parallax)
        assertEquals(40.dp, metrics.playVisual)
        val resolved = resolveNavaTokens(ThemeSettings(), dark = true).header
        assertEquals(168.dp, resolved.expanded)
        assertEquals(64.dp, resolved.collapsed)
        assertEquals(16.dp, resolved.parallax)
        assertEquals(40.dp, resolved.playVisual)
    }
}
