// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class MiniPlayerMotionTest {
    @Test
    fun commitThresholdIsThirtyPercentOfTheWidth() {
        assertEquals(90f, miniCommitPx(300f), 0.001f)
        assertEquals(64f, miniCommitPx(0f), 0.001f)
        assertEquals(64f, miniCommitPx(1f), 0.001f)
    }
}
