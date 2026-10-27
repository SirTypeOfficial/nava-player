// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReorderMathTest {
    @Test
    fun `clamps the target and rejects a no-op`() {
        assertNull(reorderTarget(0, 0, 3))
        assertNull(reorderTarget(-1, 1, 3))
        assertNull(reorderTarget(0, 1, 0))
        assertNull(reorderTarget(0, 1, 1))
        assertEquals(2, reorderTarget(0, 9, 3))
        assertEquals(0, reorderTarget(2, -4, 3))
        assertEquals(1, reorderTarget(0, 1, 3))
    }

    @Test
    fun `drag step counts whole row heights`() {
        assertEquals(0, dragStep(10f, 48f))
        assertEquals(1, dragStep(48f, 48f))
        assertEquals(1, dragStep(90f, 48f))
        assertEquals(-2, dragStep(-100f, 48f))
        assertEquals(0, dragStep(20f, 0f))
    }
}
