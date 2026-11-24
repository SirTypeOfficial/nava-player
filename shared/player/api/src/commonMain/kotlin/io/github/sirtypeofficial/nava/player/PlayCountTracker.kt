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
    private var started: Boolean = false

    fun onPosition(visitId: String, positionMs: Long, durationMs: Long): Long? {
        enter(visitId)
        if (counted) return null
        val threshold = thresholdMs(durationMs) ?: return null
        if (positionMs < threshold) return null
        counted = true
        return clock()
    }

    /** Clock time once per visit, when the song is playing and position >= START_MS. For Recently played. */
    fun onStarted(visitId: String, positionMs: Long, isPlaying: Boolean): Long? {
        enter(visitId)
        if (started || !isPlaying || positionMs < START_MS) return null
        started = true
        return clock()
    }

    /** The same song starts again (repeat one, tapped again, media item transition). */
    fun newVisit() {
        visitId = null
        counted = false
        started = false
    }

    private fun enter(visitId: String) {
        if (visitId != this.visitId) {
            this.visitId = visitId
            counted = false
            started = false
        }
    }

    companion object {
        const val CAP_MS: Long = 30_000L
        const val START_MS: Long = 3_000L

        fun thresholdMs(durationMs: Long): Long? {
            if (durationMs <= 0L) return null
            return minOf(CAP_MS, durationMs / 2)
        }
    }
}
