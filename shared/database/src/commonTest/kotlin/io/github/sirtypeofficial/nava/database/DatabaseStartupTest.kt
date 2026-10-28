// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

class DatabaseStartupTest {
    @Test
    fun warmUpRunsOnTheInjectedDispatcher() = runTest {
        val events = mutableListOf<String>()
        val io = object : CoroutineDispatcher() {
            override fun isDispatchNeeded(context: CoroutineContext): Boolean = true

            override fun dispatch(context: CoroutineContext, block: Runnable) {
                events += "io"
                block.run()
            }
        }
        DatabaseStartup(io) { events += "open" }.warmUp(this)
        advanceUntilIdle()
        assertEquals(listOf("io", "open"), events)
    }
}
