// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class PlaylistSummaryRow(
    val id: String,
    val name: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val entryCount: Int,
)

data class PlaylistEntryRow(
    val position: Int,
    val clusterKey: String,
    val copyId: String,
    val locator: String,
    val title: String?,
    val durationMs: Long?,
    val mediaStoreAlbumId: Long?,
    val mediaStoreId: Long?,
)

data class PlaylistCopyRow(
    val copyId: String,
    val clusterKey: String,
    val sourceKind: String,
    val title: String,
    val durationMs: Long,
    val path: String?,
    val remoteUniqueId: String?,
)

data class ClusterCopyRow(
    val copyId: String,
    val clusterKey: String,
    val title: String,
    val addedAtMs: Long,
    val sourceKind: String,
    val durationMs: Long,
    val preferred: Int,
    val mediaStoreAlbumId: Long?,
    val mediaStoreId: Long?,
    val fileName: String? = null,
)

data class M3uCopyRow(
    val copyId: String,
    val clusterKey: String,
    val sourceKind: String,
    val title: String,
    val durationMs: Long,
    val path: String?,
    val remoteUniqueId: String?,
)

@Dao
abstract class PlaylistDao {
    @Insert
    abstract suspend fun insertPlaylist(row: PlaylistEntity)

    @Query("UPDATE playlist SET name = :name, updated_at_ms = :now WHERE id = :id")
    abstract suspend fun rename(id: String, name: String, now: Long)

    @Query("UPDATE playlist SET updated_at_ms = :now WHERE id = :id")
    abstract suspend fun touch(id: String, now: Long)

    @Query("DELETE FROM playlist WHERE id = :id")
    abstract suspend fun deletePlaylist(id: String)

    @Query("SELECT * FROM playlist WHERE id = :id")
    abstract suspend fun playlist(id: String): PlaylistEntity?

    @Query(
        """
        SELECT p.id AS id, p.name AS name, p.created_at_ms AS createdAtMs, p.updated_at_ms AS updatedAtMs,
               (SELECT COUNT(*) FROM playlist_entry e WHERE e.playlist_id = p.id) AS entryCount
        FROM playlist p
        ORDER BY p.created_at_ms, p.id
        """,
    )
    abstract fun observePlaylists(): Flow<List<PlaylistSummaryRow>>

    @Query("SELECT * FROM playlist WHERE id = :id")
    abstract fun observePlaylist(id: String): Flow<PlaylistEntity?>

    @Query(
        """
        SELECT e.position AS position, e.cluster_key AS clusterKey, e.copy_id AS copyId,
               e.locator AS locator, c.title AS title, c.duration_ms AS durationMs,
               l.media_store_album_id AS mediaStoreAlbumId, l.media_store_id AS mediaStoreId
        FROM playlist_entry e
        LEFT JOIN track_copy c ON c.id = e.copy_id
        LEFT JOIN local_audio l ON l.copy_id = e.copy_id
        WHERE e.playlist_id = :playlistId
        ORDER BY e.position
        """,
    )
    abstract fun observeEntries(playlistId: String): Flow<List<PlaylistEntryRow>>

    @Query(
        """
        SELECT e.position AS position, e.cluster_key AS clusterKey, e.copy_id AS copyId,
               e.locator AS locator, c.title AS title, c.duration_ms AS durationMs,
               l.media_store_album_id AS mediaStoreAlbumId, l.media_store_id AS mediaStoreId
        FROM playlist_entry e
        LEFT JOIN track_copy c ON c.id = e.copy_id
        LEFT JOIN local_audio l ON l.copy_id = e.copy_id
        WHERE e.playlist_id = :playlistId
        ORDER BY e.position
        """,
    )
    abstract suspend fun entryRows(playlistId: String): List<PlaylistEntryRow>

    @Query(
        """
        SELECT e.position AS position, e.cluster_key AS clusterKey, e.copy_id AS copyId,
               e.locator AS locator, c.title AS title, c.duration_ms AS durationMs,
               l.media_store_album_id AS mediaStoreAlbumId, l.media_store_id AS mediaStoreId
        FROM playlist_entry e
        LEFT JOIN track_copy c ON c.id = e.copy_id
        LEFT JOIN local_audio l ON l.copy_id = e.copy_id
        WHERE e.playlist_id = :playlistId
        ORDER BY e.position
        """,
    )
    abstract fun entriesPaging(playlistId: String): PagingSource<Int, PlaylistEntryRow>

    @Query("SELECT copy_id FROM playlist_entry WHERE playlist_id = :playlistId ORDER BY position")
    abstract suspend fun entryCopyIds(playlistId: String): List<String>

    @Query("SELECT * FROM playlist_entry WHERE playlist_id = :playlistId ORDER BY position")
    abstract suspend fun entries(playlistId: String): List<PlaylistEntryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertEntry(row: PlaylistEntryEntity): Long

    @Query("DELETE FROM playlist_entry WHERE playlist_id = :playlistId")
    abstract suspend fun deleteEntries(playlistId: String)

    @Transaction
    open suspend fun replaceEntries(playlistId: String, rows: List<PlaylistEntryEntity>) {
        deleteEntries(playlistId)
        rows.forEach { insertEntry(it) }
    }

    @Query("SELECT COALESCE(cluster_id, id) FROM track_copy WHERE id = :copyId")
    abstract suspend fun clusterKeyOfCopy(copyId: String): String?

    @Query(
        """
        SELECT c.id AS copyId, COALESCE(c.cluster_id, c.id) AS clusterKey, c.source_kind AS sourceKind,
               c.title AS title, c.duration_ms AS durationMs,
               l.display_path AS path, t.remote_unique_id AS remoteUniqueId
        FROM track_copy c
        LEFT JOIN local_audio l ON l.copy_id = c.id
        LEFT JOIN telegram_audio t ON t.copy_id = c.id
        WHERE c.id = :copyId
        """,
    )
    abstract suspend fun copyForPlaylist(copyId: String): PlaylistCopyRow?

    @Query(
        """
        SELECT c.id AS copyId, COALESCE(c.cluster_id, c.id) AS clusterKey, c.source_kind AS sourceKind,
               c.title AS title, c.duration_ms AS durationMs,
               l.display_path AS path, t.remote_unique_id AS remoteUniqueId
        FROM track_copy c
        LEFT JOIN local_audio l ON l.copy_id = c.id
        LEFT JOIN telegram_audio t ON t.copy_id = c.id
        """,
    )
    abstract suspend fun m3uCopies(): List<M3uCopyRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertFavorite(row: FavoriteEntity)

    @Query("DELETE FROM favorite WHERE cluster_key = :key")
    abstract suspend fun deleteFavorite(key: String)

    @Query("SELECT * FROM favorite WHERE cluster_key = :key")
    abstract suspend fun favorite(key: String): FavoriteEntity?

    @Query("SELECT cluster_key FROM favorite")
    abstract fun observeFavoriteKeys(): Flow<List<String>>

    @Query("DELETE FROM favorite WHERE source = 'telegram'")
    abstract suspend fun deleteTelegramFavorites()

    @Query("SELECT * FROM favorite")
    abstract suspend fun allFavorites(): List<FavoriteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertStat(row: PlayStatsEntity)

    @Query("SELECT * FROM play_stats WHERE cluster_key = :clusterKey")
    abstract suspend fun stat(clusterKey: String): PlayStatsEntity?

    /** Recently played: moves last_played_at forward, keeps play_count (0 for a new row), writes no history. */
    @Transaction
    open suspend fun touchPlayed(clusterKey: String, playedAtMs: Long) {
        val current = stat(clusterKey)
        val next = if (current == null) {
            PlayStatsEntity(clusterKey, 0, playedAtMs)
        } else {
            current.copy(lastPlayedAtMs = maxOf(current.lastPlayedAtMs, playedAtMs))
        }
        insertStat(next)
    }

    @Insert
    abstract suspend fun insertHistory(row: PlayHistoryEntity)

    @Transaction
    open suspend fun writePlay(clusterKey: String, playedAtMs: Long) {
        val current = stat(clusterKey)
        val next = if (current == null) {
            PlayStatsEntity(clusterKey, 1, playedAtMs)
        } else {
            current.copy(playCount = current.playCount + 1, lastPlayedAtMs = playedAtMs)
        }
        insertStat(next)
        insertHistory(PlayHistoryEntity(clusterKey = clusterKey, playedAtMs = playedAtMs))
    }

    @Query("DELETE FROM play_history")
    abstract suspend fun deleteAllHistory()

    @Query("DELETE FROM play_stats")
    abstract suspend fun deleteAllStats()

    @Query("SELECT * FROM play_stats")
    abstract suspend fun allStats(): List<PlayStatsEntity>

    @Query("SELECT * FROM play_stats")
    abstract fun observeAllStats(): Flow<List<PlayStatsEntity>>

    @Query("SELECT * FROM play_history ORDER BY played_at_ms, id")
    abstract suspend fun history(): List<PlayHistoryEntity>

    @Query(
        """
        SELECT c.id AS copyId, COALESCE(c.cluster_id, c.id) AS clusterKey, c.title AS title,
               c.added_at_ms AS addedAtMs, c.source_kind AS sourceKind, c.duration_ms AS durationMs,
               CASE WHEN d.preferred_copy_id IS NULL OR c.id = d.preferred_copy_id THEN 1 ELSE 0 END AS preferred,
               l.media_store_album_id AS mediaStoreAlbumId, l.media_store_id AS mediaStoreId,
               COALESCE(NULLIF(l.display_path, ''), t.file_name) AS fileName
        FROM track_copy c
        LEFT JOIN duplicate_cluster d ON d.id = c.cluster_id
        LEFT JOIN local_audio l ON l.copy_id = c.id
        LEFT JOIN telegram_audio t ON t.copy_id = c.id
        """,
    )
    abstract suspend fun clusterCopies(): List<ClusterCopyRow>

    @Query(
        """
        SELECT playlist_id AS playlistId, cluster_key AS clusterKey
        FROM playlist_entry
        """,
    )
    abstract suspend fun playlistClusters(): List<PlaylistClusterRow>
}

data class PlaylistClusterRow(
    val playlistId: String,
    val clusterKey: String,
)
