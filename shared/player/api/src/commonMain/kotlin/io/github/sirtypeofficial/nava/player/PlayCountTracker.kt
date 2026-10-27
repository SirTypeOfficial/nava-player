// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

/**
 * Counts a play once per visit, when position reaches min(30s, half the duration).
 * A visit is one media id until a different id is reported.
 */
class PlayCountTracker(
    private val clock: () -> Long,
) {
    private var visitId: String? = null
    private var counted: Boolean = false

    fun onPosition(visitId: String, positionMs: Long, durationMs: Long): Long? {
        if (visitId != this.visitId) {
            this.visitId = visitId
            counted = false
        }
        if (counted) return null
        val threshold = thresholdMs(durationMs) ?: return null
        if (positionMs < threshold) return null
        counted = true
        return clock()
    }

    companion object {
        const val CAP_MS: Long = 30_000L

        fun thresholdMs(durationMs: Long): Long? {
            if (durationMs <= 0L) return null
            return minOf(CAP_MS, durationMs / 2)
        }
    }
}
