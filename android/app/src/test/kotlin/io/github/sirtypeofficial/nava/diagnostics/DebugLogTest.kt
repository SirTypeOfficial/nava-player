// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.diagnostics

import java.io.File
import java.nio.file.Files
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pre-written acceptance test for 0.8.5 item d12a (owner backlog #12, t113u). Agents must not edit.
 * A short, copyable log: only errors/crashes and targeted diagnostics, compact coded lines, repeats folded,
 * capped, kept after a crash, no paths or secrets.
 */
class DebugLogTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private fun tmp(): File = Files.createTempDirectory("navalog").toFile().resolve("debug.log")

    @Test
    fun linesAreCompactAndCoded() {
        val log = DebugLog(null, clock = { 66_840_000L }, zone = utc) // 18:34 UTC
        log.error("PLR01", "queue empty")
        assertEquals(listOf("E 18:34 PLR01 queue empty"), log.lines())
    }

    @Test
    fun repeatsAreFoldedWithACount() {
        var now = 0L
        val log = DebugLog(null, clock = { now }, zone = utc)
        repeat(5) { now += 60_000; log.error("COV01", "cover decode failed") }
        now += 60_000
        log.warn("STA01", "play not recorded")
        log.error("COV01", "cover decode failed")
        assertEquals(
            listOf("E 00:05 COV01 cover decode failed x5", "W 00:06 STA01 play not recorded", "E 00:06 COV01 cover decode failed"),
            log.lines(),
        )
    }

    @Test
    fun theLogIsCappedOldestFirstOut() {
        val log = DebugLog(null, cap = 200, zone = utc)
        repeat(450) { log.error("GEN01", "error $it") }
        val lines = log.lines()
        assertEquals(200, lines.size)
        assertTrue(lines.first().endsWith("error 250"))
        assertTrue(lines.last().endsWith("error 449"))
    }

    @Test
    fun itSurvivesARestart() {
        val file = tmp()
        val first = DebugLog(file, clock = { 0L }, zone = utc)
        first.crash("CRS01", IllegalStateException("boom"))
        val again = DebugLog(file, clock = { 0L }, zone = utc)
        assertEquals(1, again.lines().size)
        assertTrue(again.lines().single().startsWith("C 00:00 CRS01 IllegalStateException: boom"))
        again.clear()
        assertTrue(DebugLog(file, zone = utc).lines().isEmpty())
    }

    @Test
    fun noPathsSecretsControlOrBidiCharacters() {
        val log = DebugLog(null, zone = utc)
        log.error("COV01", "failed /storage/emulated/0/Music/Private/song.mp3 api_hash=abcdef0123 token: xyz\u0000\u202e\nnext")
        val line = log.lines().single()
        assertFalse(line, line.contains("/storage/emulated/0/Music"))
        assertFalse(line, line.contains("abcdef0123"))
        assertFalse(line, line.contains("xyz"))
        assertFalse(line, line.contains("\u0000"))
        assertFalse(line, line.contains("\u202e"))
        assertFalse(line, line.contains("\n"))
        assertTrue(line, line.contains("song.mp3"))
    }

    @Test
    fun longMessagesAreCut() {
        val log = DebugLog(null, zone = utc)
        log.error("GEN01", "x".repeat(10_000))
        assertTrue(log.lines().single().length < DebugLog.MAX_MESSAGE + 20)
    }

    @Test
    fun copyTextIsAllLinesJoined() {
        val log = DebugLog(null, clock = { 0L }, zone = utc)
        log.error("A1", "one")
        log.error("B2", "two")
        assertEquals("E 00:00 A1 one\nE 00:00 B2 two", log.text())
    }

    @Test
    fun aBrokenFileNeverCrashes() {
        val file = tmp()
        file.parentFile.mkdirs()
        file.writeText("garbage\n\u0000\t\t\nE\tnot-a-number\tX\t1\tmsg")
        val log = DebugLog(file, zone = utc)
        assertTrue(log.lines().isEmpty())
        log.error("GEN01", "ok")
        assertEquals(1, log.lines().size)
    }
}
