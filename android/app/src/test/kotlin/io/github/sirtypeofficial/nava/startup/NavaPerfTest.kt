// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.startup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavaPerfTest {
    @Test
    fun disabledLoggerIsSilent() {
        val lines = mutableListOf<String>()
        NavaPerf.enable(clock = { 5L }, log = { lines += it })
        NavaPerf.disable()
        NavaPerf.markStart()
        NavaPerf.firstFrame()
        NavaPerf.libraryReady()
        assertTrue(lines.isEmpty())
    }

    @Test
    fun debugLoggerRecordsFirstFrameAndLibraryReadyOnce() {
        val lines = mutableListOf<String>()
        var now = 10L
        NavaPerf.enable(clock = { now }, log = { lines += it })
        try {
            NavaPerf.markStart()
            now = 40L
            NavaPerf.firstFrame()
            now = 90L
            NavaPerf.libraryReady()
            NavaPerf.libraryReady()
            assertEquals(listOf("time-to-first-frame 30ms", "time-to-library-ready 80ms"), lines)
        } finally {
            NavaPerf.disable()
        }
    }
}
