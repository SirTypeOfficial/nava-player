// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

import kotlin.test.Test
import kotlin.test.assertEquals

/** Pre-written acceptance test for 0.8.5 item d12a (owner backlog #12). Agents must not edit. */
class NavaDiagnosticsTest {
    @Test
    fun forwardsToTheSinkAndNeverThrows() {
        val seen = mutableListOf<String>()
        NavaDiagnostics.sink = { level, code, message -> seen += "$level $code $message" }
        NavaDiagnostics.error("PLR01", "x")
        NavaDiagnostics.warn("STA01", "y")
        NavaDiagnostics.sink = { _, _, _ -> error("broken sink") }
        NavaDiagnostics.error("GEN01", "ignored")
        NavaDiagnostics.sink = null
        NavaDiagnostics.error("GEN01", "no sink")
        assertEquals(listOf("E PLR01 x", "W STA01 y"), seen)
    }
}
