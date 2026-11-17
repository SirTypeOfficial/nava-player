// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package io.github.sirtypeofficial.nava.local.platform

import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserverDebounceTest {
    @Test
    fun secondChangeRestartsTheTwoSecondWindow() = runTest {
        var runs = 0
        val debounce = ObserverDebounce(this, 2_000) { runs += 1 }
        debounce.notifyChanged()
        advanceTimeBy(1_500)
        debounce.notifyChanged()
        advanceTimeBy(1_999)
        assertEquals(0, runs)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(1, runs)
    }
}
