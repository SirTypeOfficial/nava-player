// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TextFoldTest {
    @Test
    fun row1_foldBeyonce() {
        assertEquals("beyonce", TextFold.fold("Beyoncé"))
    }

    @Test
    fun row2_arabicYehAndKafMatchPersian() {
        assertEquals(TextFold.fold("هندونه"), TextFold.fold("هندونه"))
        assertEquals(TextFold.fold("هندونه یک"), TextFold.fold("هندونه يك"))
        assertEquals(TextFold.fold("کتاب"), TextFold.fold("كتاب"))
    }

    @Test
    fun row3_zeroWidthNonJoinerBecomesSpace() {
        assertEquals("a b", TextFold.fold("a\u200Cb"))
    }

    @Test
    fun row4_persianDigits() {
        assertEquals("123", TextFold.fold("۱۲۳"))
    }

    @Test
    fun row5_tokensCollapseSpaces() {
        assertEquals(listOf("daft", "lucky"), TextFold.tokens("  Daft   Lucky "))
    }

    @Test
    fun row11_persianQueryMatchesArabicYehTitle() {
        val query = "موسیقی"
        val title = "موسيقي"
        val foldedQuery = TextFold.fold(query)
        val foldedTitle = TextFold.fold(title)
        assertEquals(foldedQuery, foldedTitle)
        assertTrue(foldedTitle.contains(foldedQuery))
    }
}
