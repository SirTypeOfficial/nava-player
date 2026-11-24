// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.playback

import io.github.sirtypeofficial.nava.library.PlayStatsRepository
import io.github.sirtypeofficial.nava.player.PlayStatsRecorder
import org.koin.core.module.Module
import org.koin.dsl.module

class RepositoryPlayStatsRecorder(
    private val stats: PlayStatsRepository,
) : PlayStatsRecorder {
    override suspend fun recordPlay(clusterKey: String, playedAtMs: Long) {
        stats.recordPlay(clusterKey, playedAtMs)
    }

    override suspend fun recordStart(clusterKey: String, startedAtMs: Long) {
        stats.recordStart(clusterKey, startedAtMs)
    }
}

fun playStatsModule(): Module = module {
    single<PlayStatsRecorder> { RepositoryPlayStatsRecorder(get()) }
}
