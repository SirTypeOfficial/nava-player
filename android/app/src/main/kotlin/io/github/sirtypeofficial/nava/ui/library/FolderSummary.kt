// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

/** Header line of a folder screen: how many songs and how long they play together. */
data class FolderSummary(
    val songCount: Int,
    val totalDurationMs: Long,
) {
    /** Whole hours of [totalDurationMs]. */
    val hours: Long get() = totalDurationMs / 3_600_000L

    /** Minutes after [hours]. A folder that plays for under a minute (but has songs) shows 1 minute, never 0. */
    val minutes: Int get() {
        val rest = ((totalDurationMs % 3_600_000L) / 60_000L).toInt()
        return if (rest == 0 && hours == 0L && totalDurationMs > 0L) 1 else rest
    }
}

/** Unknown, negative or absurd durations (over 24 h for one file) count as 0. Never throws. */
fun folderSummary(durationsMs: List<Long>): FolderSummary {
    var total = 0L
    for (duration in durationsMs) {
        if (duration in 1..MAX_SONG_MS) total += duration
    }
    return FolderSummary(songCount = durationsMs.size, totalDurationMs = total)
}

private const val MAX_SONG_MS: Long = 24L * 3_600_000L