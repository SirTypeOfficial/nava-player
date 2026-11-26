// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.diagnostics

import io.github.sirtypeofficial.nava.installDebugLog
import io.github.sirtypeofficial.nava.model.NavaDiagnostics
import java.io.File
import java.nio.file.Files
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/** The app and Settings share one file-backed log, including a crash line written before the previous handler. */
class DebugLogInstallTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private var originalHandler: Thread.UncaughtExceptionHandler? = null

    @Before
    fun setUp() {
        originalHandler = Thread.getDefaultUncaughtExceptionHandler()
        NavaDiagnostics.sink = null
        runCatching { stopKoin() }
    }

    @After
    fun tearDown() {
        Thread.setDefaultUncaughtExceptionHandler(originalHandler)
        NavaDiagnostics.sink = null
        runCatching { stopKoin() }
    }

    @Test
    fun koinReturnsTheSameDebugLogForAppAndSettings() {
        val debugLog = DebugLog(tmp())
        installDebugLog(debugLog)
        startKoin { modules(module { single { debugLog } }) }
        val forApp = GlobalContext.get().get<DebugLog>()
        val forSettings = GlobalContext.get().get<DebugLog>()
        assertSame(debugLog, forApp)
        assertSame(forApp, forSettings)
        NavaDiagnostics.error("PLR03", "song has no playable uri")
        assertTrue(forSettings.text().contains("PLR03"))
        assertTrue(forSettings.text().contains("song has no playable uri"))
    }

    @Test
    fun crashLineIsPersistedAndReloadedBeforeThePreviousHandler() {
        val file = tmp()
        val debugLog = DebugLog(file, clock = { 0L }, zone = utc)
        val seen = mutableListOf<String>()
        Thread.setDefaultUncaughtExceptionHandler { _, error ->
            seen += if (file.readText().contains("CRS01")) "saved:${error.message}" else "missing"
        }
        installDebugLog(debugLog)
        Thread.getDefaultUncaughtExceptionHandler()!!.uncaughtException(
            Thread.currentThread(),
            IllegalStateException("boom"),
        )
        assertEquals(listOf("saved:boom"), seen)
        val again = DebugLog(file, clock = { 0L }, zone = utc)
        assertEquals(1, again.lines().size)
        assertTrue(again.lines().single().startsWith("C 00:00 CRS01 IllegalStateException: boom"))
    }

    @Test
    fun clearEmptiesTheFile() {
        val file = tmp()
        val log = DebugLog(file, clock = { 0L }, zone = utc)
        log.error("GEN01", "kept")
        assertTrue(file.readText().isNotBlank())
        log.clear()
        assertEquals("", file.readText())
        assertTrue(DebugLog(file, zone = utc).lines().isEmpty())
    }

    private fun tmp(): File = Files.createTempDirectory("navalog").toFile().resolve("debug.log")
}
