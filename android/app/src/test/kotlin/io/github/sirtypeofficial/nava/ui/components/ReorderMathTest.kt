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

    @Test
    fun `edge scroll speeds up deeper in the zone`() {
        assertEquals(0f, edgeAutoScrollSpeed(200f, 1_000f, 100f, 800f), 0.01f)
        assertEquals(-800f, edgeAutoScrollSpeed(0f, 1_000f, 100f, 800f), 0.01f)
        assertEquals(-400f, edgeAutoScrollSpeed(50f, 1_000f, 100f, 800f), 0.01f)
        assertEquals(800f, edgeAutoScrollSpeed(1_000f, 1_000f, 100f, 800f), 0.01f)
        assertEquals(400f, edgeAutoScrollSpeed(950f, 1_000f, 100f, 800f), 0.01f)
        assertEquals(0f, edgeAutoScrollSpeed(10f, 0f, 100f, 800f), 0.01f)
    }
}
