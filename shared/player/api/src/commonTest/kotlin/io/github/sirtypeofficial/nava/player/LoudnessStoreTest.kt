// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LoudnessStoreTest {
    @Test
    fun roundTripKeepsOrderAndIdsThatContainTabs() {
        val entries = listOf(
            LoudnessEntry("track-a", -18.5),
            LoudnessEntry("album\t2", -14.25),
        )
        assertEquals(entries, decodeLoudnessLog(encodeLoudnessLog(entries)))
    }

    @Test
    fun corruptLinesAreSkippedAndALaterIdWins() {
        val raw = """
            0	-18.0	track-a
            this is bad
            1	nope	track-b
            2	-12.5	track-b
            3	-5	
            4	NaN	track-c
            
            9	-21.0	track-a
        """.trimIndent()
        val decoded = decodeLoudnessLog(raw)
        assertEquals(listOf("track-b", "track-a"), decoded.map { it.mediaId })
        assertEquals(-12.5, decoded[0].lufs)
        assertEquals(-21.0, decoded[1].lufs)
    }

    @Test
    fun capDropsTheOldestAndARefreshKeepsTheId() {
        var entries = emptyList<LoudnessEntry>()
        for (index in 0 until LOUDNESS_CAP + 1) {
            entries = rememberLoudness(entries, "id$index", -20.0)
        }
        assertEquals(LOUDNESS_CAP, entries.size)
        assertEquals("id1", entries.first().mediaId)
        assertEquals("id$LOUDNESS_CAP", entries.last().mediaId)

        var small = emptyList<LoudnessEntry>()
        small = rememberLoudness(small, "a", -10.0, cap = 2)
        small = rememberLoudness(small, "b", -11.0, cap = 2)
        small = rememberLoudness(small, "a", -12.0, cap = 2)
        small = rememberLoudness(small, "c", -13.0, cap = 2)
        assertEquals(listOf("a", "c"), small.map { it.mediaId })
        assertEquals(-12.0, small[0].lufs)
        assertEquals(small, rememberLoudness(small, "", -5.0, cap = 2))
        assertEquals(small, rememberLoudness(small, "a", Double.NaN, cap = 2))
    }

    @Test
    fun rememberNeedsThirtySecondsOrTheEndAndARealReading() {
        assertFalse(shouldRememberLoudness(29_999L, naturalEnd = false, lufs = -20.0))
        assertTrue(shouldRememberLoudness(30_000L, naturalEnd = false, lufs = -20.0))
        assertTrue(shouldRememberLoudness(1_000L, naturalEnd = true, lufs = -20.0))
        assertFalse(shouldRememberLoudness(60_000L, naturalEnd = true, lufs = null))
        assertFalse(shouldRememberLoudness(60_000L, naturalEnd = true, lufs = Double.NaN))
        assertNull(decodeLoudnessLog("").firstOrNull())
    }
}
