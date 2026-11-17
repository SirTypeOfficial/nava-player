// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.format

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatClockTest {
    @Test
    fun formatsMinutesAndHoursWithIsolates() {
        assertEquals("\u20661:05\u2069", formatClock(65_000))
        assertEquals("\u20661:01:01\u2069", formatClock(3_661_000))
        assertEquals("\u20660:00\u2069", formatClock(-1))
    }
}
