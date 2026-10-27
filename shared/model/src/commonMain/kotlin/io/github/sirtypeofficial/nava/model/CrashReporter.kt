// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

/**
 * Optional crash and non-fatal reporting.
 *
 * Never pass file paths, titles, phone numbers, Telegram ids, or any other
 * personal data into [breadcrumb] or [recordNonFatal].
 */
interface CrashReporter {
    val isAvailable: Boolean

    fun setCollectionEnabled(enabled: Boolean)

    fun recordNonFatal(area: ErrorArea, error: Throwable)

    fun breadcrumb(message: String)
}

enum class ErrorArea {
    Scan,
    Player,
    Telegram,
    Database,
    Other,
}

object NoopCrashReporter : CrashReporter {
    override val isAvailable: Boolean = false

    override fun setCollectionEnabled(enabled: Boolean) = Unit

    override fun recordNonFatal(area: ErrorArea, error: Throwable) = Unit

    override fun breadcrumb(message: String) = Unit
}
