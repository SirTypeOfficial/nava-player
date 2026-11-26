// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** The scroller divides its height into equal bands, one per letter that exists. */
class AlphabetTouchTest {
    @Test
    fun fingerPositionSelectsTheBandUnderIt() {
        assertEquals(0, alphabetTouchIndex(0f, 300f, 3))
        assertEquals(1, alphabetTouchIndex(100f, 300f, 3))
        assertEquals(2, alphabetTouchIndex(250f, 300f, 3))
        assertEquals(2, alphabetTouchIndex(10_000f, 300f, 3))
        assertEquals(0, alphabetTouchIndex(-20f, 300f, 3))
        assertEquals(0, alphabetTouchIndex(40f, 0f, 4))
    }
}
