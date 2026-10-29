// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingSwitchTest {
    @Test
    fun rowTitleClickTogglesTheValue() {
        var checked = false
        applySettingSwitchRowChange(enabled = true, checked = checked) { checked = it }
        assertEquals(true, checked)
        applySettingSwitchRowChange(enabled = true, checked = checked) { checked = it }
        assertEquals(false, checked)
    }

    @Test
    fun disabledRowDoesNotToggle() {
        var checked = true
        applySettingSwitchRowChange(enabled = false, checked = checked) { checked = it }
        assertEquals(true, checked)
    }
}
