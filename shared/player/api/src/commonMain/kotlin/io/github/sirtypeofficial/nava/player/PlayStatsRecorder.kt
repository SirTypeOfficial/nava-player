// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

/**
 * Playback reports a counted play here.
 * [clusterKey] is the current media id (a copy id). The library implementation stores it on the cluster.
 */
interface PlayStatsRecorder {
    suspend fun recordPlay(clusterKey: String, playedAtMs: Long)

    suspend fun recordStart(clusterKey: String, startedAtMs: Long) = Unit
}
