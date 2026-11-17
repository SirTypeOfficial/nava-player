// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.telegram

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginQrTest {
    @Test
    fun sampleLoginLinkProducesANonEmptyMatrix() {
        val matrix = encodeLoginQr("tg://login?token=sample")
        assertTrue(matrix.width > 8)
        assertEquals(matrix.width, matrix.height)
        assertFalse(matrix.isDark(0, 0))
        assertFalse(matrix.isDark(matrix.width - 1, matrix.height - 1))
        var dark = 0
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix.isDark(x, y)) dark += 1
            }
        }
        assertTrue(dark > 0)
    }
}
