// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException

class ReportSanitizedTest {
    @Test
    fun stripsMessageAndCauseAndSkipsCancellation() {
        val reporter = RecordingCrashReporter()
        val original = IOException("content://media/external/audio/1 /storage/Music/secret.mp3", IllegalStateException("nested path"))
        reporter.reportSanitized(ErrorArea.Scan, original)

        val (area, reported) = reporter.nonFatal.single()
        val sanitized = reported as SanitizedError
        assertEquals(ErrorArea.Scan, area)
        assertEquals(original::class.java.name, sanitized.originalType)
        assertEquals(original::class.java.name, sanitized.message)
        assertNull(sanitized.cause)
        assertTrue(sanitized.stackTrace.contentEquals(original.stackTrace))
        assertTrue("secret" !in sanitized.toString())

        reporter.reportSanitized(ErrorArea.Player, CancellationException("stopped"))
        assertEquals(1, reporter.nonFatal.size)
    }
}

private class RecordingCrashReporter : CrashReporter {
    override val isAvailable: Boolean = true
    val nonFatal = mutableListOf<Pair<ErrorArea, Throwable>>()

    override fun setCollectionEnabled(enabled: Boolean) = Unit

    override fun recordNonFatal(area: ErrorArea, error: Throwable) {
        nonFatal += area to error
    }

    override fun breadcrumb(message: String) = Unit
}
