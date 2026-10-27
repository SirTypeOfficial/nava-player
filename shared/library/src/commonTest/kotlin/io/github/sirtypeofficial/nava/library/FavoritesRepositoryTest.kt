// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.DuplicateClusterEntity
import io.github.sirtypeofficial.nava.database.TrackCopyEntity
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class FavoritesRepositoryTest {
    @Test
    fun clusterHeartMarksEveryMember() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val dao = db.libraryDao()
            dao.insertCluster(DuplicateClusterEntity("group", "L3", "local-a", "rules", 2, 1))
            dao.upsertCopy(copy("local-a", "group"))
            dao.upsertCopy(copy("local-b", "group"))
            val favorites = FavoritesRepositoryImpl(db.playlistDao()) { 5L }
            favorites.toggle("group", FavoriteSource.Local)
            assertTrue(favorites.isFavorite("group"))
            assertTrue(favorites.readsAsFavorite("local-a"))
            assertTrue(favorites.readsAsFavorite("local-b"))
            assertEquals(setOf("group"), favorites.observe().first())
            favorites.toggle("group", FavoriteSource.Local)
            assertFalse(favorites.readsAsFavorite("local-a"))
            assertFalse(favorites.readsAsFavorite("local-b"))
        } finally {
            db.close()
        }
    }

    @Test
    fun clearTelegramRemovesOnlyTelegramFavorites() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val favorites = FavoritesRepositoryImpl(db.playlistDao()) { 5L }
            favorites.toggle("local-song", FavoriteSource.Local)
            favorites.toggle("tg-song", FavoriteSource.Telegram)
            favorites.clearTelegram()
            assertTrue(favorites.isFavorite("local-song"))
            assertFalse(favorites.isFavorite("tg-song"))
        } finally {
            db.close()
        }
    }
}

private fun copy(id: String, clusterId: String) = TrackCopyEntity(
    id = id,
    accountScope = "device",
    title = id,
    artistDisplay = "Ada",
    albumDisplay = null,
    durationMs = 180_000,
    bitrateBps = null,
    codec = "Mp3",
    lossless = false,
    sizeBytes = 10,
    fastHash = null,
    sourceKind = "mediaStore",
    clusterId = clusterId,
    manualPreferred = false,
    hidden = false,
    addedAtMs = 1,
    updatedAtMs = 1,
)
