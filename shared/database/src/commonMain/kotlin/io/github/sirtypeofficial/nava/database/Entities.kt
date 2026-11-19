// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "account")
data class AccountEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "kind") val kind: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
)

@Entity(
    tableName = "telegram_chat",
    primaryKeys = ["account_id", "chat_id"],
)
data class TelegramChatEntity(
    @ColumnInfo(name = "account_id") val accountId: String,
    @ColumnInfo(name = "chat_id") val chatId: Long,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "chat_type") val chatType: String,
    @ColumnInfo(name = "imported") val imported: Boolean,
    @ColumnInfo(name = "priority_rank") val priorityRank: Int?,
    @ColumnInfo(name = "last_synced_at_ms") val lastSyncedAtMs: Long?,
)

@Entity(tableName = "saf_root")
data class SafRootEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "tree_uri") val treeUri: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "added_at_ms") val addedAtMs: Long,
)

@Entity(
    tableName = "track_copy",
    foreignKeys = [
        ForeignKey(
            entity = DuplicateClusterEntity::class,
            parentColumns = ["id"],
            childColumns = ["cluster_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["cluster_id"]),
        Index(value = ["source_kind"]),
        Index(value = ["title"]),
        Index(value = ["title_folded"]),
        Index(value = ["artist_folded"]),
        Index(value = ["album_folded"]),
        Index(value = ["added_at_ms"]),
    ],
)
data class TrackCopyEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "account_scope") val accountScope: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "artist_display") val artistDisplay: String,
    @ColumnInfo(name = "album_display") val albumDisplay: String?,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
    @ColumnInfo(name = "bitrate_bps") val bitrateBps: Int?,
    @ColumnInfo(name = "codec") val codec: String,
    @ColumnInfo(name = "lossless") val lossless: Boolean,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long?,
    @ColumnInfo(name = "fast_hash") val fastHash: String?,
    @ColumnInfo(name = "source_kind") val sourceKind: String,
    @ColumnInfo(name = "cluster_id") val clusterId: String?,
    @ColumnInfo(name = "manual_preferred") val manualPreferred: Boolean,
    @ColumnInfo(name = "hidden") val hidden: Boolean,
    @ColumnInfo(name = "added_at_ms") val addedAtMs: Long,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
    @ColumnInfo(name = "title_folded", defaultValue = "''") val titleFolded: String = "",
    @ColumnInfo(name = "artist_folded", defaultValue = "''") val artistFolded: String = "",
    @ColumnInfo(name = "album_folded", defaultValue = "''") val albumFolded: String = "",
    @ColumnInfo(name = "replay_gain_track_db") val replayGainTrackDb: Float? = null,
    @ColumnInfo(name = "replay_gain_track_peak") val replayGainTrackPeak: Float? = null,
    @ColumnInfo(name = "replay_gain_album_db") val replayGainAlbumDb: Float? = null,
    @ColumnInfo(name = "replay_gain_album_peak") val replayGainAlbumPeak: Float? = null,
    @ColumnInfo(name = "replay_gain_seen", defaultValue = "0") val replayGainSeen: Boolean = false,
)

@Entity(
    tableName = "telegram_audio",
    foreignKeys = [
        ForeignKey(
            entity = TrackCopyEntity::class,
            parentColumns = ["id"],
            childColumns = ["copy_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["remote_unique_id"]),
        Index(value = ["account_id", "chat_id"]),
        Index(value = ["account_id", "chat_id", "message_id"], unique = true),
        Index(value = ["local_copy_id"]),
    ],
)
data class TelegramAudioEntity(
    @PrimaryKey @ColumnInfo(name = "copy_id") val copyId: String,
    @ColumnInfo(name = "account_id") val accountId: String,
    @ColumnInfo(name = "chat_id") val chatId: Long,
    @ColumnInfo(name = "message_id") val messageId: Long,
    @ColumnInfo(name = "remote_unique_id") val remoteUniqueId: String,
    @ColumnInfo(name = "remote_file_id") val remoteFileId: String,
    @ColumnInfo(name = "mime") val mime: String?,
    @ColumnInfo(name = "file_name") val fileName: String?,
    @ColumnInfo(name = "caption") val caption: String?,
    @ColumnInfo(name = "message_epoch_sec") val messageEpochSec: Long,
    @ColumnInfo(name = "downloaded") val downloaded: Boolean,
    @ColumnInfo(name = "local_path") val localPath: String?,
    @ColumnInfo(name = "local_copy_id") val localCopyId: String? = null,
)

@Entity(
    tableName = "local_audio",
    foreignKeys = [
        ForeignKey(
            entity = TrackCopyEntity::class,
            parentColumns = ["id"],
            childColumns = ["copy_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["size_bytes"]),
    ],
)
data class LocalAudioEntity(
    @PrimaryKey @ColumnInfo(name = "copy_id") val copyId: String,
    @ColumnInfo(name = "locator_kind") val locatorKind: String,
    @ColumnInfo(name = "media_store_id") val mediaStoreId: Long?,
    @ColumnInfo(name = "volume_name") val volumeName: String?,
    @ColumnInfo(name = "document_uri") val documentUri: String?,
    @ColumnInfo(name = "display_path") val displayPath: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "mtime_ms") val mtimeMs: Long,
    @ColumnInfo(name = "relative_folder") val relativeFolder: String,
    @ColumnInfo(name = "saf_root_id") val safRootId: String?,
    @ColumnInfo(name = "media_store_album_id") val mediaStoreAlbumId: Long? = null,
    @ColumnInfo(name = "source_id") val sourceId: String? = null,
)

@Entity(tableName = "duplicate_cluster")
data class DuplicateClusterEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "level") val level: String,
    @ColumnInfo(name = "preferred_copy_id") val preferredCopyId: String,
    @ColumnInfo(name = "preference_source") val preferenceSource: String,
    @ColumnInfo(name = "member_count") val memberCount: Int,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

@Entity(
    tableName = "duplicate_edge",
    primaryKeys = ["copy_lo", "copy_hi"],
)
data class DuplicateEdgeEntity(
    @ColumnInfo(name = "copy_lo") val copyLo: String,
    @ColumnInfo(name = "copy_hi") val copyHi: String,
    @ColumnInfo(name = "level") val level: String,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

@Entity(
    tableName = "duplicate_exception",
    primaryKeys = ["copy_lo", "copy_hi"],
)
data class DuplicateExceptionEntity(
    @ColumnInfo(name = "copy_lo") val copyLo: String,
    @ColumnInfo(name = "copy_hi") val copyHi: String,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
)

@Entity(
    tableName = "artist",
    indices = [Index(value = ["sort_key"])],
)
data class ArtistEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "sort_key") val sortKey: String,
)

@Entity(tableName = "artist_alias")
data class ArtistAliasEntity(
    @PrimaryKey @ColumnInfo(name = "alias_key") val aliasKey: String,
    @ColumnInfo(name = "artist_id") val artistId: String,
)

@Entity(
    tableName = "album",
    indices = [Index(value = ["sort_key"])],
)
data class AlbumEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "artist_id") val artistId: String?,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "sort_key") val sortKey: String,
    @ColumnInfo(name = "year") val year: Int?,
)

@Entity(
    tableName = "copy_artist",
    primaryKeys = ["copy_id", "artist_id"],
    foreignKeys = [
        ForeignKey(
            entity = TrackCopyEntity::class,
            parentColumns = ["id"],
            childColumns = ["copy_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class CopyArtistEntity(
    @ColumnInfo(name = "copy_id") val copyId: String,
    @ColumnInfo(name = "artist_id") val artistId: String,
    @ColumnInfo(name = "position") val position: Int,
)

@Entity(
    tableName = "copy_album",
    foreignKeys = [
        ForeignKey(
            entity = TrackCopyEntity::class,
            parentColumns = ["id"],
            childColumns = ["copy_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class CopyAlbumEntity(
    @PrimaryKey @ColumnInfo(name = "copy_id") val copyId: String,
    @ColumnInfo(name = "album_id") val albumId: String,
    @ColumnInfo(name = "disc", defaultValue = "1") val disc: Int = 1,
    @ColumnInfo(name = "track_number") val trackNumber: Int?,
)

@Entity(tableName = "playlist")
data class PlaylistEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

@Entity(
    tableName = "playlist_entry",
    primaryKeys = ["playlist_id", "position"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlist_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["playlist_id", "cluster_key"], unique = true),
    ],
)
data class PlaylistEntryEntity(
    @ColumnInfo(name = "playlist_id") val playlistId: String,
    @ColumnInfo(name = "position") val position: Int,
    @ColumnInfo(name = "cluster_key") val clusterKey: String,
    @ColumnInfo(name = "copy_id") val copyId: String,
    @ColumnInfo(name = "locator") val locator: String,
)

@Entity(
    tableName = "favorite",
    indices = [Index(value = ["source"])],
)
data class FavoriteEntity(
    @PrimaryKey @ColumnInfo(name = "cluster_key") val clusterKey: String,
    @ColumnInfo(name = "source") val source: String,
    @ColumnInfo(name = "favorited_at_ms") val favoritedAtMs: Long,
)

@Entity(
    tableName = "play_stats",
    indices = [
        Index(value = ["last_played_at_ms"]),
        Index(value = ["play_count", "last_played_at_ms"]),
    ],
)
data class PlayStatsEntity(
    @PrimaryKey @ColumnInfo(name = "cluster_key") val clusterKey: String,
    @ColumnInfo(name = "play_count") val playCount: Int,
    @ColumnInfo(name = "last_played_at_ms") val lastPlayedAtMs: Long,
)

@Entity(
    tableName = "play_history",
    indices = [Index(value = ["cluster_key"])],
)
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "cluster_key") val clusterKey: String,
    @ColumnInfo(name = "played_at_ms") val playedAtMs: Long,
)

@Entity(tableName = "playback_queue")
data class PlaybackQueueEntity(
    @PrimaryKey @ColumnInfo(name = "position") val position: Int,
    @ColumnInfo(name = "entry_id") val entryId: String,
    @ColumnInfo(name = "copy_id") val copyId: String,
    @ColumnInfo(name = "origin") val origin: String,
)

@Entity(tableName = "playback_state")
data class PlaybackStateEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Int,
    @ColumnInfo(name = "current_index") val currentIndex: Int,
    @ColumnInfo(name = "position_ms") val positionMs: Long,
    @ColumnInfo(name = "shuffle") val shuffle: Boolean,
    @ColumnInfo(name = "repeat_mode") val repeatMode: String,
    @ColumnInfo(name = "context_label") val contextLabel: String?,
    @ColumnInfo(name = "unshuffled_json") val unshuffledJson: String,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

@Entity(
    tableName = "hidden_items",
    indices = [
        Index(value = ["kind", "key"], unique = true),
    ],
)
data class HiddenItemEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "kind") val kind: String,
    @ColumnInfo(name = "key") val key: String,
    @ColumnInfo(name = "label") val label: String,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
)

@Entity(tableName = "pinned_folders")
data class PinnedFolderEntity(
    @PrimaryKey @ColumnInfo(name = "folder_key") val folderKey: String,
    @ColumnInfo(name = "kind") val kind: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "position") val position: Int,
    @ColumnInfo(name = "pinned_at") val pinnedAt: Long,
)

@Entity(tableName = "library_meta")
data class LibraryMetaEntity(
    @PrimaryKey @ColumnInfo(name = "key") val key: String,
    @ColumnInfo(name = "value") val value: String,
)
