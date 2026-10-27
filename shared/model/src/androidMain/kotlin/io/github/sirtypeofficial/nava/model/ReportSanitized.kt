// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

import kotlinx.coroutines.CancellationException

/**
 * Throwable safe to hand to [CrashReporter.recordNonFatal].
 *
 * [originalType] is the JVM class name only. The original message and cause are
 * dropped because MediaStore and player failures often embed paths.
 */
class SanitizedError(val originalType: String) : RuntimeException(originalType)

fun CrashReporter.reportSanitized(area: ErrorArea, error: Throwable) {
    if (error is CancellationException) return
    val sanitized = SanitizedError(error::class.java.name)
    sanitized.stackTrace = error.stackTrace
    recordNonFatal(area, sanitized)
}
