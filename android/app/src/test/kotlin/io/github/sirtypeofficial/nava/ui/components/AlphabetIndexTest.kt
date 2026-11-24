// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pre-written acceptance test for 0.8.5 item f2 (owner backlog #2 and #3). Agents must not edit.
 * The side scroller shows ONLY the letters that the songs (or folders) actually start with (t103u), Persian too.
 */
class AlphabetIndexTest {
    @Test
    fun onlyLettersThatExistAreShownInAlphabetOrder() {
        val labels = listOf("Adele - Hello.mp3", "Coldplay - Yellow.mp3", "coldplay 2.mp3", "Muse.mp3")
        assertEquals(
            listOf(AlphabetEntry("A", 0), AlphabetEntry("C", 1), AlphabetEntry("M", 3)),
            alphabetIndex(labels),
        )
    }

    @Test
    fun persianLettersComeAfterLatinInPersianOrder() {
        val labels = listOf("محسن چاوشی", "Beatles", "آرش", "ابی", "پویا", "شادمهر")
        assertEquals(
            listOf("B", "ا", "پ", "ش", "م"),
            alphabetIndex(labels).map { it.letter },
        )
        // آرش and ابی share the letter ا; the first one in the list wins
        assertEquals(2, alphabetIndex(labels).first { it.letter == "ا" }.firstIndex)
    }

    @Test
    fun arabicFormsMapToPersianLetters() {
        assertEquals("ی", alphabetKey("يگانه"))
        assertEquals("ک", alphabetKey("كيان"))
    }

    @Test
    fun digitsAndOtherScriptsGoToHashAtTheEnd() {
        val labels = listOf("01 Intro.mp3", "Zed", "Ёлка", "東京")
        assertEquals(listOf("Z", "#"), alphabetIndex(labels).map { it.letter })
        assertEquals(0, alphabetIndex(labels).last().firstIndex)
    }

    @Test
    fun leadingPunctuationBidiAndNulAreSkipped() {
        assertEquals("H", alphabetKey("\u0000\u202e  ...(hello)"))
        assertEquals("E", alphabetKey("\"Éclair\""))
        assertNull(alphabetKey("...---"))
        assertNull(alphabetKey(""))
    }

    @Test
    fun hostileLabelsNeverCrash() {
        val labels = listOf("\uD800", "x".repeat(10_000), "\u0000", "", "😀 smile", "\u200c\u200fنوا")
        val entries = alphabetIndex(labels)
        assertEquals(listOf("S", "X", "ن"), entries.map { it.letter })
    }

    @Test
    fun emptyListHasNoLetters() {
        assertEquals(emptyList<AlphabetEntry>(), alphabetIndex(emptyList()))
    }
}
