// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.FavoriteEntity
import io.github.sirtypeofficial.nava.database.PlaylistDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class FavoriteSource(val storage: String) {
    Local("local"),
    Telegram("telegram"),
}

interface FavoritesRepository {
    suspend fun toggle(clusterKey: String, source: FavoriteSource)
    fun observe(): Flow<Set<String>>
    suspend fun isFavorite(clusterKey: String): Boolean
    suspend fun readsAsFavorite(copyId: String): Boolean
    suspend fun clearTelegram()
}

class FavoritesRepositoryImpl(
    private val dao: PlaylistDao,
    private val clock: () -> Long,
) : FavoritesRepository {
    override suspend fun toggle(clusterKey: String, source: FavoriteSource) {
        if (dao.favorite(clusterKey) != null) {
            dao.deleteFavorite(clusterKey)
        } else {
            dao.upsertFavorite(FavoriteEntity(clusterKey, source.storage, clock()))
        }
    }

    override fun observe(): Flow<Set<String>> = dao.observeFavoriteKeys().map { it.toSet() }

    override suspend fun isFavorite(clusterKey: String): Boolean = dao.favorite(clusterKey) != null

    override suspend fun readsAsFavorite(copyId: String): Boolean {
        val key = dao.clusterKeyOfCopy(copyId) ?: return false
        return isFavorite(key)
    }

    override suspend fun clearTelegram() {
        dao.deleteTelegramFavorites()
    }
}
