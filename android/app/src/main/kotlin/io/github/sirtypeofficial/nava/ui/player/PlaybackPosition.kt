// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

internal fun displayedPositionMs(
    positionMs: Long,
    isPlaying: Boolean,
    durationMs: Long,
    sampledAtMs: Long,
    nowMs: Long,
): Long {
    val base = positionMs.coerceAtLeast(0)
    if (!isPlaying) return base
    val advanced = base + (nowMs - sampledAtMs).coerceAtLeast(0)
    return if (durationMs > 0) advanced.coerceIn(0, durationMs) else advanced
}
