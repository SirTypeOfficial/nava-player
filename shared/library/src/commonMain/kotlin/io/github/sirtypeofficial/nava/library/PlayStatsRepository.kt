// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.PlaylistDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** One cluster row from `play_stats`. Missing clusters are absent, not zero. */
data class ClusterPlayStat(
    val playCount: Int,
    val lastPlayedAtMs: Long,
)

interface PlayStatsRepository {
    /**
     * [clusterKey] may be a cluster id or a copy id. A copy id is stored on its cluster.
     */
    suspend fun recordPlay(clusterKey: String, at: Long)
    suspend fun recordStart(clusterKey: String, at: Long) = Unit
    suspend fun clearHistory()

    /** Keyed by the cluster id stored in `play_stats`. */
    fun observeStats(): Flow<Map<String, ClusterPlayStat>> = flowOf(emptyMap())
}

class PlayStatsRepositoryImpl(
    private val dao: PlaylistDao,
) : PlayStatsRepository {
    override suspend fun recordPlay(clusterKey: String, at: Long) {
        val resolved = dao.clusterKeyOfCopy(clusterKey) ?: clusterKey
        dao.writePlay(resolved, at)
    }

    override suspend fun recordStart(clusterKey: String, at: Long) {
        val resolved = dao.clusterKeyOfCopy(clusterKey) ?: clusterKey
        dao.touchPlayed(resolved, at)
    }

    override suspend fun clearHistory() {
        dao.deleteAllHistory()
        dao.deleteAllStats()
    }

    override fun observeStats(): Flow<Map<String, ClusterPlayStat>> =
        dao.observeAllStats().map { rows ->
            rows.associate { row ->
                row.clusterKey to ClusterPlayStat(row.playCount, row.lastPlayedAtMs)
            }
        }
}
