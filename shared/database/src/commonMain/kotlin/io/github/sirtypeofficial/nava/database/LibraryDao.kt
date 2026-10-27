// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class StoredCopyRow(
    val id: String,
    val sourceKind: String,
    val accountScope: String,
    val title: String,
    val artistDisplay: String,
    val albumDisplay: String?,
    val durationMs: Long,
    val bitrateBps: Int?,
    val codec: String,
    val lossless: Boolean,
    val sizeBytes: Long?,
    val clusterId: String?,
    val addedAtMs: Long,
    val displayPath: String?,
    val downloaded: Int,
    val relativeFolder: String?,
    val chatId: Long?,
    val albumId: String?,
    val manualPreferred: Boolean,
    val memberCount: Int,
)

data class AlbumRow(
    val id: String,
    val title: String,
    val artistName: String?,
    val year: Int?,
    val trackCount: Long,
)

data class ArtistRow(
    val id: String,
    val name: String,
    val albumCount: Long,
    val trackCount: Long,
)

data class SummaryRow(
    val copyCount: Long,
    val clusterCount: Long,
    val telegramCount: Long,
    val localCount: Long,
)

@Dao
abstract class LibraryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertCopy(copy: TrackCopyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertTelegram(audio: TelegramAudioEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertLocalAudio(audio: LocalAudioEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertArtist(artist: ArtistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAlbum(album: AlbumEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertCopyArtist(link: CopyArtistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertCopyAlbum(link: CopyAlbumEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertMeta(row: LibraryMetaEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertException(row: DuplicateExceptionEntity)

    @Query("DELETE FROM copy_artist WHERE copy_id = :copyId")
    abstract suspend fun deleteCopyArtists(copyId: String)

    @Query("DELETE FROM copy_album WHERE copy_id = :copyId")
    abstract suspend fun deleteCopyAlbum(copyId: String)

    @Query("DELETE FROM track_copy WHERE id IN (:ids)")
    abstract suspend fun deleteCopies(ids: List<String>)

    @Query("SELECT * FROM track_copy WHERE id = :id")
    abstract suspend fun track(id: String): TrackCopyEntity?

    @Query("SELECT * FROM telegram_audio WHERE copy_id = :id")
    abstract suspend fun telegramAudio(id: String): TelegramAudioEntity?

    @Query("SELECT * FROM local_audio WHERE copy_id = :id")
    abstract suspend fun localAudio(id: String): LocalAudioEntity?

    @Query("SELECT COUNT(*) FROM playlist WHERE id = '$FAVORITES_PLAYLIST_ID'")
    abstract suspend fun countFavorites(): Int

    @Query("SELECT id FROM track_copy WHERE source_kind = 'mediaStore'")
    abstract suspend fun mediaStoreIds(): List<String>

    @Query("SELECT value FROM library_meta WHERE key = :key")
    abstract suspend fun meta(key: String): String?

    @Query("UPDATE telegram_chat SET imported = 0 WHERE account_id = :accountId")
    abstract suspend fun clearImported(accountId: String)

    @Query("UPDATE telegram_chat SET imported = 1 WHERE account_id = :accountId AND chat_id IN (:chatIds)")
    abstract suspend fun markImported(accountId: String, chatIds: List<Long>)

    @Query(
        "UPDATE duplicate_cluster SET preferred_copy_id = :copyId, preference_source = 'manual', updated_at_ms = :now " +
            "WHERE id = :clusterId",
    )
    abstract suspend fun setClusterPreferred(clusterId: String, copyId: String, now: Long)

    @Query("UPDATE track_copy SET manual_preferred = CASE WHEN id = :copyId THEN 1 ELSE 0 END WHERE cluster_id = :clusterId")
    abstract suspend fun setManualFlag(clusterId: String, copyId: String)

    @Query("UPDATE duplicate_cluster SET preference_source = 'rules', updated_at_ms = :now WHERE id = :clusterId")
    abstract suspend fun clearClusterPreferred(clusterId: String, now: Long)

    @Query("UPDATE track_copy SET manual_preferred = 0 WHERE cluster_id = :clusterId")
    abstract suspend fun clearManualFlags(clusterId: String)

    @Query("SELECT copy_id FROM copy_album WHERE album_id = :albumId")
    abstract suspend fun copiesInAlbum(albumId: String): List<String>

    @Query("SELECT copy_id FROM copy_artist WHERE artist_id = :artistId")
    abstract suspend fun copiesForArtist(artistId: String): List<String>

    @Query("SELECT id FROM album WHERE artist_id = :artistId ORDER BY sort_key")
    abstract suspend fun albumIdsForArtist(artistId: String): List<String>

    @Transaction
    open suspend fun upsertMediaStore(copy: TrackCopyEntity, local: LocalAudioEntity, artist: ArtistEntity?, album: AlbumEntity?) {
        upsertCopy(copy)
        upsertLocalAudio(local)
        deleteCopyArtists(copy.id)
        deleteCopyAlbum(copy.id)
        if (artist != null) {
            upsertArtist(artist)
            upsertCopyArtist(CopyArtistEntity(copy.id, artist.id, 0))
        }
        if (album != null) {
            upsertAlbum(album)
            upsertCopyAlbum(CopyAlbumEntity(copy.id, album.id, disc = 1, trackNumber = null))
        }
    }

    @Query(
        """
        SELECT
            c.id AS id,
            c.source_kind AS sourceKind,
            c.account_scope AS accountScope,
            c.title AS title,
            c.artist_display AS artistDisplay,
            c.album_display AS albumDisplay,
            c.duration_ms AS durationMs,
            c.bitrate_bps AS bitrateBps,
            c.codec AS codec,
            c.lossless AS lossless,
            c.size_bytes AS sizeBytes,
            c.cluster_id AS clusterId,
            c.added_at_ms AS addedAtMs,
            COALESCE(l.display_path, t.file_name, c.id) AS displayPath,
            CASE WHEN c.source_kind != 'telegram' OR t.downloaded != 0 THEN 1 ELSE 0 END AS downloaded,
            l.relative_folder AS relativeFolder,
            t.chat_id AS chatId,
            ca.album_id AS albumId,
            c.manual_preferred AS manualPreferred,
            COALESCE(d.member_count, 1) AS memberCount
        FROM track_copy c
        LEFT JOIN local_audio l ON l.copy_id = c.id
        LEFT JOIN telegram_audio t ON t.copy_id = c.id
        LEFT JOIN copy_album ca ON ca.copy_id = c.id
        LEFT JOIN duplicate_cluster d ON d.id = c.cluster_id
        ORDER BY c.title, c.artist_display, c.id
        """,
    )
    abstract fun observeCopies(): Flow<List<StoredCopyRow>>

    @Query(
        """
        SELECT a.id AS id, a.display_name AS title, ar.display_name AS artistName, a.year AS year,
               COUNT(ca.copy_id) AS trackCount
        FROM album a
        LEFT JOIN artist ar ON ar.id = a.artist_id
        LEFT JOIN copy_album ca ON ca.album_id = a.id
        GROUP BY a.id
        ORDER BY a.sort_key, a.id
        """,
    )
    abstract fun observeAlbumRows(): Flow<List<AlbumRow>>

    @Query(
        """
        SELECT ar.id AS id, ar.display_name AS name,
               COUNT(DISTINCT ca.album_id) AS albumCount,
               COUNT(DISTINCT car.copy_id) AS trackCount
        FROM artist ar
        LEFT JOIN copy_artist car ON car.artist_id = ar.id
        LEFT JOIN copy_album ca ON ca.copy_id = car.copy_id
        GROUP BY ar.id
        ORDER BY ar.sort_key, ar.id
        """,
    )
    abstract fun observeArtistRows(): Flow<List<ArtistRow>>

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM track_copy) AS copyCount,
            (SELECT COUNT(*) FROM duplicate_cluster) AS clusterCount,
            (SELECT COUNT(*) FROM track_copy WHERE source_kind = 'telegram') AS telegramCount,
            (SELECT COUNT(*) FROM track_copy WHERE source_kind IN ('mediaStore', 'saf')) AS localCount
        FROM library_meta
        WHERE key = '${LibraryMetaKeys.SCHEMA_NOTE}'
        """,
    )
    abstract fun observeSummaryRows(): Flow<List<SummaryRow>>

    @Query("SELECT * FROM track_copy WHERE id = :id")
    abstract fun observeTrack(id: String): Flow<TrackCopyEntity?>

    @Query("SELECT * FROM track_copy WHERE cluster_id = :clusterId ORDER BY title, id")
    abstract suspend fun tracksInCluster(clusterId: String): List<TrackCopyEntity>
}
