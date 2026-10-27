// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtworkAccentTest {
    @Test
    fun `vibrant wins then dominant then muted`() {
        assertEquals(1, pickArtworkAccent(1, 2, 3))
        assertEquals(2, pickArtworkAccent(null, 2, 3))
        assertEquals(3, pickArtworkAccent(null, null, 3))
        assertNull(pickArtworkAccent(null, null, null))
    }
}
