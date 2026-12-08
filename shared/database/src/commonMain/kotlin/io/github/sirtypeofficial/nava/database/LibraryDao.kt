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
    val mediaStoreAlbumId: Long?,
    val preferredCopyId: String?,
    val localCopyId: String?,
    val mediaStoreId: Long?,
    val remoteUniqueId: String? = null,
    val documentUri: String? = null,
    val artistId: String? = null,
)

data class AlbumRow(
    val id: String,
    val title: String,
    val artistName: String?,
    val year: Int?,
    val trackCount: Long,
    val mediaStoreAlbumId: Long?,
)

data class ArtistRow(
    val id: String,
    val name: String,
    val albumCount: Long,
    val trackCount: Long,
)

data class DedupSourceRow(
    val id: String,
    val title: String,
    val artistDisplay: String,
    val albumDisplay: String?,
    val durationMs: Long,
    val bitrateBps: Int?,
    val lossless: Boolean,
    val sizeBytes: Long?,
    val fastHash: String?,
    val sourceKind: String,
    val addedAtMs: Long,
    val manualPreferred: Boolean,
    val clusterId: String?,
    val remoteUniqueId: String?,
    val fileName: String?,
    val downloaded: Int,
    val mediaStoreAlbumId: Long?,
    val mtimeMs: Long?,
    val linkedCopyId: String?,
)

data class ClusterMemberUpdate(
    val copyId: String,
    val clusterId: String,
    val manualPreferred: Boolean,
)

data class SummaryRow(
    val copyCount: Long,
    val clusterCount: Long,
    val telegramCount: Long,
    val localCount: Long,
)

data class MediaStoreSnapshotRow(
    val mediaStoreId: Long?,
    val copyId: String,
    val sizeBytes: Long?,
    val mtimeMs: Long?,
    val fastHash: String?,
    val clusterId: String?,
    val manualPreferred: Boolean,
    val hidden: Boolean,
    val addedAtMs: Long,
    val trackGainDb: Float?,
    val trackPeak: Float?,
    val albumGainDb: Float?,
    val albumPeak: Float?,
    val replayGainSeen: Boolean,
    val displayPath: String,
    val durationMs: Long,
)

data class ReplayGainRow(
    val albumDisplay: String?,
    val trackGainDb: Float?,
    val trackPeak: Float?,
    val albumGainDb: Float?,
    val albumPeak: Float?,
)

data class MediaStoreUpsert(
    val copy: TrackCopyEntity,
    val local: LocalAudioEntity,
    val artist: ArtistEntity?,
    val album: AlbumEntity?,
    val moreArtists: List<ArtistEntity> = emptyList(),
    val trackNumber: Int? = null,
)

data class ExternalKnownRow(
    val documentUri: String?,
    val copyId: String,
    val sizeBytes: Long,
    val mtimeMs: Long,
    val fastHash: String?,
    val clusterId: String?,
    val manualPreferred: Boolean,
    val hidden: Boolean,
    val addedAtMs: Long,
    val trackGainDb: Float?,
    val trackPeak: Float?,
    val albumGainDb: Float?,
    val albumPeak: Float?,
    val replayGainSeen: Boolean,
)

data class ExternalSourceRef(
    val copyId: String,
    val sourceId: String?,
)

data class FastHashRow(val id: String, val fastHash: String?)

data class CopyClusterKey(val id: String, val clusterId: String?)

data class TelegramFileRef(
    val copyId: String,
    val remoteFileId: String,
    val chatId: Long,
)

data class LocalDocumentRow(
    val copyId: String,
    val documentUri: String?,
)

data class LocalSizeCandidate(
    val id: String,
    val title: String,
    val artistDisplay: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val sourceKind: String,
    val displayPath: String,
)

data class TelegramLocalLinkRow(
    val telegramCopyId: String,
    val localCopyId: String,
    val displayPath: String,
    val documentUri: String?,
)

data class TelegramOwnPathRow(
    val copyId: String,
    val localPath: String,
)

data class ChatTitleRow(
    val chatId: Long,
    val title: String,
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
    abstract suspend fun deleteCopyRows(ids: List<String>)

    @Query("SELECT id AS id, cluster_id AS clusterId FROM track_copy WHERE id IN (:ids)")
    abstract suspend fun clusterKeysFor(ids: List<String>): List<CopyClusterKey>

    @Query(
        "SELECT COUNT(*) FROM track_copy WHERE cluster_id = :key OR (cluster_id IS NULL AND id = :key)",
    )
    abstract suspend fun copiesUsingClusterKey(key: String): Int

    @Query("DELETE FROM play_stats WHERE cluster_key = :key")
    abstract suspend fun deleteStatsForCluster(key: String)

    @Query("DELETE FROM play_history WHERE cluster_key = :key")
    abstract suspend fun deleteHistoryForCluster(key: String)

    @Query("DELETE FROM favorite WHERE cluster_key = :key")
    abstract suspend fun deleteFavoriteForCluster(key: String)

    @Transaction
    open suspend fun deleteCopies(ids: List<String>) {
        if (ids.isEmpty()) return
        val keys = clusterKeysFor(ids).map { it.clusterId ?: it.id }.distinct()
        deleteCopyRows(ids)
        keys.forEach { key ->
            if (copiesUsingClusterKey(key) == 0) {
                deleteStatsForCluster(key)
                deleteHistoryForCluster(key)
                deleteFavoriteForCluster(key)
            }
        }
    }

    @Query("SELECT * FROM track_copy WHERE id = :id")
    abstract suspend fun track(id: String): TrackCopyEntity?

    @Query("SELECT * FROM telegram_audio WHERE copy_id = :id")
    abstract suspend fun telegramAudio(id: String): TelegramAudioEntity?

    @Query("SELECT copy_id AS copyId, remote_file_id AS remoteFileId, chat_id AS chatId FROM telegram_audio")
    abstract suspend fun telegramFiles(): List<TelegramFileRef>

    @Query(
        """
        SELECT c.id AS id, c.title AS title, c.artist_display AS artistDisplay,
            c.duration_ms AS durationMs, l.size_bytes AS sizeBytes, c.source_kind AS sourceKind,
            l.display_path AS displayPath
        FROM local_audio l
        INNER JOIN track_copy c ON c.id = l.copy_id
        WHERE l.size_bytes = :sizeBytes
        """,
    )
    abstract suspend fun localCopiesBySize(sizeBytes: Long): List<LocalSizeCandidate>

    @Query(
        """
        SELECT t.copy_id AS telegramCopyId, l.copy_id AS localCopyId,
            l.display_path AS displayPath, l.document_uri AS documentUri
        FROM telegram_audio t
        INNER JOIN local_audio l ON l.copy_id = t.local_copy_id
        WHERE t.local_copy_id IS NOT NULL AND t.local_copy_id != ''
        """,
    )
    abstract suspend fun telegramLocalLinks(): List<TelegramLocalLinkRow>

    @Query(
        """
        SELECT copy_id AS copyId, local_path AS localPath
        FROM telegram_audio
        WHERE local_path IS NOT NULL AND local_path != ''
        """,
    )
    abstract suspend fun telegramOwnPaths(): List<TelegramOwnPathRow>

    @Query("SELECT chat_id AS chatId, title AS title FROM telegram_chat")
    abstract suspend fun chatTitles(): List<ChatTitleRow>

    @Query("SELECT * FROM hidden_items ORDER BY created_at_ms, id")
    abstract fun observeHidden(): Flow<List<HiddenItemEntity>>

    @Query("SELECT * FROM hidden_items ORDER BY created_at_ms, id")
    abstract suspend fun hiddenItems(): List<HiddenItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertHidden(row: HiddenItemEntity)

    @Query("DELETE FROM hidden_items WHERE kind = :kind AND `key` = :key")
    abstract suspend fun deleteHidden(kind: String, key: String)

    @Query("DELETE FROM hidden_items")
    abstract suspend fun deleteAllHidden()

    @Transaction
    open suspend fun upsertTelegramTrack(
        copy: TrackCopyEntity,
        audio: TelegramAudioEntity,
        artist: ArtistEntity?,
        artistLink: CopyArtistEntity?,
    ) {
        upsertCopy(copy)
        upsertTelegram(audio)
        deleteCopyArtists(copy.id)
        if (artist != null && artistLink != null) {
            upsertArtist(artist)
            upsertCopyArtist(artistLink)
        }
    }

    @Query("SELECT * FROM local_audio WHERE copy_id = :id")
    abstract suspend fun localAudio(id: String): LocalAudioEntity?

    @Query(
        """
        SELECT l.document_uri AS documentUri, l.copy_id AS copyId, l.size_bytes AS sizeBytes,
            l.mtime_ms AS mtimeMs, c.fast_hash AS fastHash, c.cluster_id AS clusterId,
            c.manual_preferred AS manualPreferred, c.hidden AS hidden, c.added_at_ms AS addedAtMs,
            c.replay_gain_track_db AS trackGainDb, c.replay_gain_track_peak AS trackPeak,
            c.replay_gain_album_db AS albumGainDb, c.replay_gain_album_peak AS albumPeak,
            c.replay_gain_seen AS replayGainSeen
        FROM local_audio l
        INNER JOIN track_copy c ON c.id = l.copy_id
        WHERE l.source_id = :sourceId
        """,
    )
    abstract suspend fun externalKnown(sourceId: String): List<ExternalKnownRow>

    @Query(
        """
        SELECT copy_id AS copyId, source_id AS sourceId
        FROM local_audio
        WHERE source_id IS NOT NULL AND source_id LIKE :prefix || '%'
        """,
    )
    abstract suspend fun externalSources(prefix: String): List<ExternalSourceRef>

    @Query(
        """
        SELECT copy_id AS copyId, document_uri AS documentUri
        FROM local_audio
        WHERE document_uri IS NOT NULL AND document_uri != ''
        """,
    )
    abstract suspend fun localDocumentUris(): List<LocalDocumentRow>

    @Query("SELECT id FROM track_copy WHERE source_kind IN ('mediaStore', 'telegram_downloaded')")
    abstract suspend fun mediaStoreIds(): List<String>

    @Query("SELECT value FROM library_meta WHERE key = :key")
    abstract suspend fun meta(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertTelegramChat(chat: TelegramChatEntity)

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
    open suspend fun upsertMediaStoreBatch(rows: List<MediaStoreUpsert>) {
        rows.forEach { row -> writeMediaStore(row) }
    }

    @Query("UPDATE track_copy SET fast_hash = :fastHash, updated_at_ms = :now WHERE id = :id")
    abstract suspend fun updateFastHash(id: String, fastHash: String?, now: Long)

    @Transaction
    open suspend fun updateFastHashBatch(rows: List<FastHashRow>, now: Long) {
        rows.forEach { row -> updateFastHash(row.id, row.fastHash, now) }
    }

    @Query(
        """
        SELECT
            l.media_store_id AS mediaStoreId,
            c.id AS copyId,
            c.size_bytes AS sizeBytes,
            l.mtime_ms AS mtimeMs,
            c.fast_hash AS fastHash,
            c.cluster_id AS clusterId,
            c.manual_preferred AS manualPreferred,
            c.hidden AS hidden,
            c.added_at_ms AS addedAtMs,
            c.replay_gain_track_db AS trackGainDb,
            c.replay_gain_track_peak AS trackPeak,
            c.replay_gain_album_db AS albumGainDb,
            c.replay_gain_album_peak AS albumPeak,
            c.replay_gain_seen AS replayGainSeen,
            l.display_path AS displayPath,
            c.duration_ms AS durationMs
        FROM local_audio l
        INNER JOIN track_copy c ON c.id = l.copy_id
        WHERE c.source_kind IN ('mediaStore', 'telegram_downloaded') AND l.media_store_id IS NOT NULL
        """,
    )
    abstract suspend fun mediaStoreSnapshots(): List<MediaStoreSnapshotRow>

    @Query(
        """
        SELECT album_display AS albumDisplay,
            replay_gain_track_db AS trackGainDb,
            replay_gain_track_peak AS trackPeak,
            replay_gain_album_db AS albumGainDb,
            replay_gain_album_peak AS albumPeak
        FROM track_copy WHERE id = :id
        """,
    )
    abstract suspend fun replayGain(id: String): ReplayGainRow?

    private suspend fun writeMediaStore(row: MediaStoreUpsert) {
        upsertCopy(row.copy)
        upsertLocalAudio(row.local)
        deleteCopyArtists(row.copy.id)
        deleteCopyAlbum(row.copy.id)
        val artists = listOfNotNull(row.artist) + row.moreArtists
        artists.forEachIndexed { index, artist ->
            upsertArtist(artist)
            upsertCopyArtist(CopyArtistEntity(row.copy.id, artist.id, index))
        }
        val album = row.album
        if (album != null) {
            upsertAlbum(album)
            upsertCopyAlbum(CopyAlbumEntity(row.copy.id, album.id, disc = 1, trackNumber = row.trackNumber))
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
            COALESCE(d.member_count, 1) AS memberCount,
            l.media_store_album_id AS mediaStoreAlbumId,
            d.preferred_copy_id AS preferredCopyId,
            t.local_copy_id AS localCopyId,
            l.media_store_id AS mediaStoreId,
            t.remote_unique_id AS remoteUniqueId,
            (
                SELECT car.artist_id FROM copy_artist car
                WHERE car.copy_id = c.id
                ORDER BY car.position
                LIMIT 1
            ) AS artistId,
            l.document_uri AS documentUri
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
               COUNT(ca.copy_id) AS trackCount,
               MIN(l.media_store_album_id) AS mediaStoreAlbumId
        FROM album a
        LEFT JOIN artist ar ON ar.id = a.artist_id
        LEFT JOIN copy_album ca ON ca.album_id = a.id
        LEFT JOIN local_audio l ON l.copy_id = ca.copy_id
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
            (SELECT COUNT(*) FROM track_copy WHERE source_kind IN ('telegram', 'telegram_downloaded')) AS telegramCount,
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

    @Query("SELECT * FROM duplicate_exception")
    abstract suspend fun duplicateExceptions(): List<DuplicateExceptionEntity>

    @Query("UPDATE track_copy SET cluster_id = NULL, manual_preferred = 0")
    abstract suspend fun clearClusterMembership()

    @Query("DELETE FROM duplicate_edge")
    abstract suspend fun deleteDuplicateEdges()

    @Query("DELETE FROM duplicate_cluster")
    abstract suspend fun deleteDuplicateClusters()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertCluster(row: DuplicateClusterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertEdge(row: DuplicateEdgeEntity)

    @Query(
        "UPDATE track_copy SET cluster_id = :clusterId, manual_preferred = :manual WHERE id = :copyId",
    )
    abstract suspend fun assignCluster(copyId: String, clusterId: String, manual: Boolean)

    @Transaction
    open suspend fun replaceDuplicateGraph(
        clusters: List<DuplicateClusterEntity>,
        edges: List<DuplicateEdgeEntity>,
        members: List<ClusterMemberUpdate>,
    ) {
        clearClusterMembership()
        deleteDuplicateEdges()
        deleteDuplicateClusters()
        clusters.forEach { insertCluster(it) }
        edges.forEach { insertEdge(it) }
        members.forEach { assignCluster(it.copyId, it.clusterId, it.manualPreferred) }
    }

    @Query(
        """
        SELECT
            c.id AS id,
            c.title AS title,
            c.artist_display AS artistDisplay,
            c.album_display AS albumDisplay,
            c.duration_ms AS durationMs,
            c.bitrate_bps AS bitrateBps,
            c.lossless AS lossless,
            c.size_bytes AS sizeBytes,
            c.fast_hash AS fastHash,
            c.source_kind AS sourceKind,
            c.added_at_ms AS addedAtMs,
            c.manual_preferred AS manualPreferred,
            c.cluster_id AS clusterId,
            t.remote_unique_id AS remoteUniqueId,
            COALESCE(t.file_name, l.display_path) AS fileName,
            CASE WHEN c.source_kind != 'telegram' OR t.downloaded != 0 THEN 1 ELSE 0 END AS downloaded,
            l.media_store_album_id AS mediaStoreAlbumId,
            l.mtime_ms AS mtimeMs,
            t.local_copy_id AS linkedCopyId
        FROM track_copy c
        LEFT JOIN local_audio l ON l.copy_id = c.id
        LEFT JOIN telegram_audio t ON t.copy_id = c.id
        """,
    )
    abstract suspend fun dedupSources(): List<DedupSourceRow>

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
            COALESCE(d.member_count, 1) AS memberCount,
            l.media_store_album_id AS mediaStoreAlbumId,
            d.preferred_copy_id AS preferredCopyId,
            t.local_copy_id AS localCopyId,
            l.media_store_id AS mediaStoreId,
            t.remote_unique_id AS remoteUniqueId,
            (
                SELECT car.artist_id FROM copy_artist car
                WHERE car.copy_id = c.id
                ORDER BY car.position
                LIMIT 1
            ) AS artistId,
            l.document_uri AS documentUri
        FROM track_copy c
        LEFT JOIN local_audio l ON l.copy_id = c.id
        LEFT JOIN telegram_audio t ON t.copy_id = c.id
        LEFT JOIN copy_album ca ON ca.copy_id = c.id
        LEFT JOIN duplicate_cluster d ON d.id = c.cluster_id
        WHERE (
            c.title_folded LIKE :infix
            OR c.artist_folded LIKE :infix
            OR c.album_folded LIKE :infix
        )
        AND (:hide = 0 OR c.cluster_id IS NULL OR c.id = d.preferred_copy_id)
        ORDER BY CASE
            WHEN c.title_folded LIKE :prefix THEN 0
            WHEN c.artist_folded LIKE :prefix THEN 1
            WHEN c.album_folded LIKE :prefix THEN 2
            WHEN c.title_folded LIKE :infix THEN 3
            WHEN c.artist_folded LIKE :infix THEN 4
            WHEN c.album_folded LIKE :infix THEN 5
            ELSE 6
        END, c.title, c.id
        """,
    )
    abstract suspend fun searchCopies(prefix: String, infix: String, hide: Int): List<StoredCopyRow>

    /**
     * Changes when tracks, hidden rows, duplicate picks, or album/artist links change.
     * Search keeps a folded index until this string changes. One row even when the tables are empty.
     */
    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM track_copy) || '|' ||
            (SELECT COALESCE(SUM(updated_at_ms), 0) FROM track_copy) || '|' ||
            (SELECT COUNT(*) FROM hidden_items) || '|' ||
            (SELECT COALESCE(SUM(created_at_ms), 0) FROM hidden_items) || '|' ||
            (SELECT COUNT(*) FROM duplicate_cluster) || '|' ||
            (SELECT COALESCE(SUM(updated_at_ms), 0) FROM duplicate_cluster) || '|' ||
            (SELECT COALESCE(SUM(length(preferred_copy_id)), 0) FROM duplicate_cluster) || '|' ||
            (SELECT COUNT(*) FROM album) || '|' ||
            (SELECT COUNT(*) FROM artist) || '|' ||
            (SELECT COUNT(*) FROM copy_artist) || '|' ||
            (SELECT COUNT(*) FROM copy_album)
        """,
    )
    abstract suspend fun searchGeneration(): String

    @Query(
        """
        SELECT copy_id AS copyId, artist_id AS artistId, position AS position
        FROM copy_artist
        """,
    )
    abstract suspend fun copyArtistLinks(): List<CopyArtistLink>
}

data class CopyArtistLink(
    val copyId: String,
    val artistId: String,
    val position: Int,
)
