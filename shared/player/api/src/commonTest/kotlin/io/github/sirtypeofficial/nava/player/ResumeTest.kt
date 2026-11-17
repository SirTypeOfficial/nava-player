// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ResumeTest {
    @Test
    fun roundTripKeepsIndexAndPosition() {
        val state = ResumeState(listOf("a", "b", "c"), 1, 12_500, shuffle = true, repeat = RepeatMode.One)
        val decoded = ResumeCodec.decode(ResumeCodec.encode(state))
        assertEquals(state, decoded)
    }

    @Test
    fun versionOneFilesStillRestoreWithoutShuffle() {
        val decoded = ResumeCodec.decode("1\n1\n12500\na\nb\n")
        assertEquals(ResumeState(listOf("a", "b"), 1, 12_500), decoded)
        assertEquals(false, decoded!!.shuffle)
        assertEquals(RepeatMode.Off, decoded.repeat)
    }

    @Test
    fun emptyAndGarbageDecodeToNull() {
        assertEquals("", ResumeCodec.encode(ResumeState(emptyList(), 0, 0)))
        assertNull(ResumeCodec.decode(""))
        assertNull(ResumeCodec.decode("nope"))
        assertNull(ResumeCodec.decode("1\n2\n10\nonly\n"))
        assertNull(ResumeCodec.decode("1\n0\n-1\na\n"))
    }

    @Test
    fun capsAtFiveThousandAroundTheCurrentItem() {
        val ids = (0 until 5_001).map { "id$it" }
        val encoded = ResumeCodec.encode(ResumeState(ids, 5_000, 40))
        val decoded = ResumeCodec.decode(encoded)
        assertEquals(ResumeCodec.MAX_ITEMS, decoded!!.mediaIds.size)
        assertEquals("id5000", decoded.mediaIds[decoded.index])
        assertTrue(decoded.index in decoded.mediaIds.indices)
        assertFalse(decoded.mediaIds.contains("id0"))
    }

    @Test
    fun throttleWritesOnPauseAndEveryFiveSeconds() {
        assertFalse(ResumeThrottle.shouldWrite(0, 4_999, pauseOrStop = false))
        assertTrue(ResumeThrottle.shouldWrite(0, 5_000, pauseOrStop = false))
        assertTrue(ResumeThrottle.shouldWrite(4_000, 4_100, pauseOrStop = true))
        assertEquals(5_000L, ResumeThrottle.INTERVAL_MS)
    }
}
