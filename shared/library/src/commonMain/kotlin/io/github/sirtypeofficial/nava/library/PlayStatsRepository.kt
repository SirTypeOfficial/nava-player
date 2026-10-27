// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.PlaylistDao

interface PlayStatsRepository {
    /**
     * [clusterKey] may be a cluster id or a copy id. A copy id is stored on its cluster.
     */
    suspend fun recordPlay(clusterKey: String, at: Long)
    suspend fun clearHistory()
}

class PlayStatsRepositoryImpl(
    private val dao: PlaylistDao,
) : PlayStatsRepository {
    override suspend fun recordPlay(clusterKey: String, at: Long) {
        val resolved = dao.clusterKeyOfCopy(clusterKey) ?: clusterKey
        dao.writePlay(resolved, at)
    }

    override suspend fun clearHistory() {
        dao.deleteAllHistory()
        dao.deleteAllStats()
    }
}
