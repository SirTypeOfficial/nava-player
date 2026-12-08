// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.diagnostics

import java.nio.file.Files
import java.util.TimeZone
import org.junit.Assert.assertTrue
import org.junit.Test

/** The startup log must not drop lines that were already on disk when the first write arrives before the background read. */
class DebugLogStartupTest {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun deferredLoadKeepsTheSavedLogAndTheLineWrittenImmediately() {
        val file = Files.createTempDirectory("navalog").toFile().resolve("debug.log")
        DebugLog(file, clock = { 0L }, zone = utc).error("OLD1", "kept")
        val log = DebugLog(file, clock = { 60_000L }, zone = utc, loadOnCaller = false)
        log.warn("NEW1", "added")
        val again = DebugLog(file, clock = { 120_000L }, zone = utc)
        val lines = again.lines()
        assertTrue(lines.any { it.contains("OLD1") && it.contains("kept") })
        assertTrue(lines.any { it.contains("NEW1") && it.contains("added") })
        file.delete()
    }
}
