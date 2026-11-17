// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LyricsParseTest {
    @Test
    fun stampsFractionsMultipleTagsOffsetAndMetadata() {
        val dotted = parseLrc("[01:02.03]Hello")!!
        assertEquals(62_030L, dotted.lines.single().timeMs)
        assertEquals("Hello", dotted.lines.single().text)
        assertTrue(dotted.synced)

        val colon = parseLrc("[01:02:03]Hello")!!
        assertEquals(62_030L, colon.lines.single().timeMs)
        val whole = parseLrc("[01:02]Hello")!!
        assertEquals(62_000L, whole.lines.single().timeMs)
        assertEquals(62_030L, parseLrc("[01:02:030]Hello")!!.lines.single().timeMs)
        assertEquals(500L, parseLrc("[00:00.5]Hi")!!.lines.single().timeMs)

        val chorus = parseLrc("[00:01.00][00:40.00]Chorus\n[00:20.00]Mid")!!
        assertEquals(listOf(1_000L, 20_000L, 40_000L), chorus.lines.map { it.timeMs })
        assertEquals(listOf("Chorus", "Mid", "Chorus"), chorus.lines.map { it.text })

        val shifted = parseLrc("[offset:+1500]\n[00:01.00]Hi\n[ar:Someone]\n[ti:Title]")!!
        assertEquals(1, shifted.lines.size)
        assertEquals(2_500L, shifted.lines.single().timeMs)
        val earlier = parseLrc("[offset:-500]\n[00:01.00]Hi")!!
        assertEquals(500L, earlier.lines.single().timeMs)
        assertNull(parseLrc("[offset:+100]\n[ar:Nobody]"))
    }

    @Test
    fun bomCrlfBlankLinesAndStableSort() {
        val synced = parseLrc("\uFEFF[00:02.00]Second\r\n[00:01.00]First-a\r[00:01.00]First-b\n")!!
        assertEquals(listOf("First-a", "First-b", "Second"), synced.lines.map { it.text })
        assertEquals(listOf(1_000L, 1_000L, 2_000L), synced.lines.map { it.timeMs })

        val plain = parseLrc("\r\n\r\nHello\r\n\r\nWorld\r\n\r\n")!!
        assertFalse(plain.synced)
        assertEquals(listOf("Hello", "", "World"), plain.lines.map { it.text })
        assertTrue(plain.lines.all { it.timeMs == null })
        assertNull(parseLrc("\n\n  \n"))
        assertFalse(parseLrc("[01:61]Nope")!!.synced)
    }

    @Test
    fun currentLineIndexUsesBinarySearch() {
        val lines = parseLrc(
            "[00:00.00]A\n[00:01.00]B\n[00:02.00]C\n[00:02.00]D\n[00:04.00]E",
        )!!.lines
        assertEquals(-1, currentLineIndex(emptyList(), 0))
        assertEquals(-1, currentLineIndex(lines, -1))
        assertEquals(0, currentLineIndex(lines, 0))
        assertEquals(0, currentLineIndex(lines, 999))
        assertEquals(1, currentLineIndex(lines, 1_000))
        assertEquals(3, currentLineIndex(lines, 2_000))
        assertEquals(3, currentLineIndex(lines, 3_999))
        assertEquals(4, currentLineIndex(lines, 9_000))
        val plain = parseLrc("Hello\nWorld")!!.lines
        assertEquals(-1, currentLineIndex(plain, 0))
    }

    @Test
    fun currentLineIndexBeforeFirstAndAfterLast() {
        val lines = parseLrc("[00:01.00]Only")!!.lines
        assertEquals(-1, currentLineIndex(lines, 0))
        assertEquals(-1, currentLineIndex(lines, 999))
        assertEquals(0, currentLineIndex(lines, 1_000))
        assertEquals(0, currentLineIndex(lines, Long.MAX_VALUE))
    }
}
