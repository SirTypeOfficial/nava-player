// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import org.junit.Assert.assertEquals
import org.junit.Test

/** Pre-written acceptance test for 0.8.5 item f1 (owner backlog #1). Agents must not edit. */
class FolderSummaryTest {
    @Test
    fun countsSongsAndAddsTheirDurations() {
        val summary = folderSummary(listOf(180_000L, 240_000L, 3_600_000L))
        assertEquals(3, summary.songCount)
        assertEquals(4_020_000L, summary.totalDurationMs)
        assertEquals(1L, summary.hours)
        assertEquals(7, summary.minutes)
    }

    @Test
    fun unknownOrBrokenDurationsCountAsZeroButTheSongStillCounts() {
        val summary = folderSummary(listOf(0L, -1L, Long.MIN_VALUE, Long.MAX_VALUE, 120_000L))
        assertEquals(5, summary.songCount)
        assertEquals(120_000L, summary.totalDurationMs)
        assertEquals(0L, summary.hours)
        assertEquals(2, summary.minutes)
    }

    @Test
    fun emptyFolderIsZero() {
        val summary = folderSummary(emptyList())
        assertEquals(0, summary.songCount)
        assertEquals(0L, summary.hours)
        assertEquals(0, summary.minutes)
    }

    @Test
    fun underAMinuteShowsOneMinute() {
        assertEquals(1, folderSummary(listOf(20_000L)).minutes)
    }

    @Test
    fun sixThousandSongsDoNotOverflow() {
        val summary = folderSummary(List(6_500) { 240_000L })
        assertEquals(6_500, summary.songCount)
        assertEquals(433L, summary.hours)
        assertEquals(20, summary.minutes)
    }
}
