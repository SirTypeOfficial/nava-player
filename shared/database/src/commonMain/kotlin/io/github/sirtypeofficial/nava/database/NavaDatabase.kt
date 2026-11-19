// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import kotlin.coroutines.CoroutineContext

object LibraryMetaKeys {
    const val MEDIASTORE_GENERATION: String = "mediastore_generation"
    const val LAST_LOCAL_SCAN_MS: String = "last_local_scan_ms"
    const val LAST_SCAN_REPORT: String = "last_scan_report"
    const val SCHEMA_NOTE: String = "schema_note"
}

@Database(
    entities = [
        AccountEntity::class,
        TelegramChatEntity::class,
        SafRootEntity::class,
        TrackCopyEntity::class,
        TelegramAudioEntity::class,
        LocalAudioEntity::class,
        DuplicateClusterEntity::class,
        DuplicateEdgeEntity::class,
        DuplicateExceptionEntity::class,
        ArtistEntity::class,
        ArtistAliasEntity::class,
        AlbumEntity::class,
        CopyArtistEntity::class,
        CopyAlbumEntity::class,
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        FavoriteEntity::class,
        PlayStatsEntity::class,
        PlayHistoryEntity::class,
        PlaybackQueueEntity::class,
        PlaybackStateEntity::class,
        LibraryMetaEntity::class,
        HiddenItemEntity::class,
        PinnedFolderEntity::class,
    ],
    version = 9,
    exportSchema = true,
)
@ConstructedBy(NavaDatabaseConstructor::class)
abstract class NavaDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun pinnedFolderDao(): PinnedFolderDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object NavaDatabaseConstructor : RoomDatabaseConstructor<NavaDatabase> {
    override fun initialize(): NavaDatabase
}

internal object LibraryMetaSeed : RoomDatabase.Callback() {
    override fun onCreate(connection: SQLiteConnection) {
        exec(
            connection,
            "INSERT INTO library_meta (key, value) VALUES ('${LibraryMetaKeys.SCHEMA_NOTE}', 'v8')",
        )
    }

    private fun exec(connection: SQLiteConnection, sql: String) {
        connection.prepare(sql).use { statement ->
            while (statement.step()) {
                // The insert returns no rows.
            }
        }
    }
}

expect fun openInMemoryNavaDatabase(queryContext: CoroutineContext): NavaDatabase

expect fun createVersion2Fixture(): String

expect fun createVersion5Fixture(): String

expect fun openNavaDatabaseFile(path: String, queryContext: CoroutineContext): NavaDatabase

expect fun deleteDatabaseFile(path: String)

/**
 * Adds folded search columns and the MediaStore album id used for artwork.
 * New columns sit at the end of each table so this matches a fresh version-2 create.
 */
object Migration1To2 : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        exec(connection, "ALTER TABLE track_copy ADD COLUMN title_folded TEXT NOT NULL DEFAULT ''")
        exec(connection, "ALTER TABLE track_copy ADD COLUMN artist_folded TEXT NOT NULL DEFAULT ''")
        exec(connection, "ALTER TABLE track_copy ADD COLUMN album_folded TEXT NOT NULL DEFAULT ''")
        exec(connection, "CREATE INDEX IF NOT EXISTS `index_track_copy_title_folded` ON `track_copy` (`title_folded`)")
        exec(connection, "CREATE INDEX IF NOT EXISTS `index_track_copy_artist_folded` ON `track_copy` (`artist_folded`)")
        exec(connection, "CREATE INDEX IF NOT EXISTS `index_track_copy_album_folded` ON `track_copy` (`album_folded`)")
        exec(connection, "ALTER TABLE local_audio ADD COLUMN media_store_album_id INTEGER")
    }

    private fun exec(connection: SQLiteConnection, sql: String) {
        connection.prepare(sql).use { statement ->
            while (statement.step()) Unit
        }
    }
}

/**
 * Replaces the unused v2 playlist / playlist_item / play_stats placeholders.
 * Those tables had no user rows beyond a favorites seed on fresh installs.
 * Library tables are left as they are.
 */
object Migration2To3 : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        exec(connection, "DROP TABLE IF EXISTS `playlist_item`")
        exec(connection, "DROP TABLE IF EXISTS `playlist`")
        exec(connection, "DROP TABLE IF EXISTS `play_stats`")
        exec(
            connection,
            "CREATE TABLE IF NOT EXISTS `playlist` (" +
                "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `created_at_ms` INTEGER NOT NULL, " +
                "`updated_at_ms` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        exec(
            connection,
            "CREATE TABLE IF NOT EXISTS `playlist_entry` (" +
                "`playlist_id` TEXT NOT NULL, `position` INTEGER NOT NULL, `cluster_key` TEXT NOT NULL, " +
                "`copy_id` TEXT NOT NULL, `locator` TEXT NOT NULL, " +
                "PRIMARY KEY(`playlist_id`, `position`), " +
                "FOREIGN KEY(`playlist_id`) REFERENCES `playlist`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)",
        )
        exec(
            connection,
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_playlist_entry_playlist_id_cluster_key` " +
                "ON `playlist_entry` (`playlist_id`, `cluster_key`)",
        )
        exec(
            connection,
            "CREATE TABLE IF NOT EXISTS `favorite` (" +
                "`cluster_key` TEXT NOT NULL, `source` TEXT NOT NULL, `favorited_at_ms` INTEGER NOT NULL, " +
                "PRIMARY KEY(`cluster_key`))",
        )
        exec(
            connection,
            "CREATE INDEX IF NOT EXISTS `index_favorite_source` ON `favorite` (`source`)",
        )
        exec(
            connection,
            "CREATE TABLE IF NOT EXISTS `play_stats` (" +
                "`cluster_key` TEXT NOT NULL, `play_count` INTEGER NOT NULL, " +
                "`last_played_at_ms` INTEGER NOT NULL, PRIMARY KEY(`cluster_key`))",
        )
        exec(
            connection,
            "CREATE TABLE IF NOT EXISTS `play_history` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `cluster_key` TEXT NOT NULL, " +
                "`played_at_ms` INTEGER NOT NULL)",
        )
        exec(
            connection,
            "CREATE INDEX IF NOT EXISTS `index_play_history_cluster_key` ON `play_history` (`cluster_key`)",
        )
    }

    private fun exec(connection: SQLiteConnection, sql: String) {
        connection.prepare(sql).use { statement ->
            while (statement.step()) Unit
        }
    }
}

/** Nullable ReplayGain columns. Existing rows stay unseen until a scan reads tags. */
object Migration3To4 : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        exec(connection, "ALTER TABLE track_copy ADD COLUMN replay_gain_track_db REAL")
        exec(connection, "ALTER TABLE track_copy ADD COLUMN replay_gain_track_peak REAL")
        exec(connection, "ALTER TABLE track_copy ADD COLUMN replay_gain_album_db REAL")
        exec(connection, "ALTER TABLE track_copy ADD COLUMN replay_gain_album_peak REAL")
        exec(connection, "ALTER TABLE track_copy ADD COLUMN replay_gain_seen INTEGER NOT NULL DEFAULT 0")
    }

    private fun exec(connection: SQLiteConnection, sql: String) {
        connection.prepare(sql).use { statement ->
            while (statement.step()) Unit
        }
    }
}

/** Links a Telegram audio row to a local file of the same bytes. Size lookup uses local_audio.size_bytes. */
object Migration4To5 : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        exec(connection, "ALTER TABLE telegram_audio ADD COLUMN local_copy_id TEXT")
        exec(
            connection,
            "CREATE INDEX IF NOT EXISTS `index_telegram_audio_local_copy_id` ON `telegram_audio` (`local_copy_id`)",
        )
    }

    private fun exec(connection: SQLiteConnection, sql: String) {
        connection.prepare(sql).use { statement ->
            while (statement.step()) Unit
        }
    }
}

/** Which external lister produced a local file. Null means MediaStore. */
object Migration6To7 : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        exec(connection, "ALTER TABLE local_audio ADD COLUMN source_id TEXT")
    }

    private fun exec(connection: SQLiteConnection, sql: String) {
        connection.prepare(sql).use { statement ->
            while (statement.step()) Unit
        }
    }
}

/** Pinned folders. Existing library rows are left as they are. */
object Migration7To8 : Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        exec(
            connection,
            "CREATE TABLE IF NOT EXISTS `pinned_folders` (" +
                "`folder_key` TEXT NOT NULL, `kind` TEXT NOT NULL, `display_name` TEXT NOT NULL, " +
                "`position` INTEGER NOT NULL, `pinned_at` INTEGER NOT NULL, PRIMARY KEY(`folder_key`))",
        )
    }

    private fun exec(connection: SQLiteConnection, sql: String) {
        connection.prepare(sql).use { statement ->
            while (statement.step()) Unit
        }
    }
}

/** Indexes for the Library smart rows. No data changes. */
object Migration8To9 : Migration(8, 9) {
    override fun migrate(connection: SQLiteConnection) {
        exec(connection, "CREATE INDEX IF NOT EXISTS `index_play_stats_last_played_at_ms` ON `play_stats` (`last_played_at_ms`)")
        exec(connection, "CREATE INDEX IF NOT EXISTS `index_play_stats_play_count_last_played_at_ms` ON `play_stats` (`play_count`, `last_played_at_ms`)")
        exec(connection, "CREATE INDEX IF NOT EXISTS `index_track_copy_added_at_ms` ON `track_copy` (`added_at_ms`)")
    }

    private fun exec(connection: SQLiteConnection, sql: String) {
        connection.prepare(sql).use { statement ->
            while (statement.step()) Unit
        }
    }
}

/** User hides: a folder (and everything under it) or one song, kept out of the index. */
object Migration5To6 : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        exec(
            connection,
            "CREATE TABLE IF NOT EXISTS `hidden_items` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`kind` TEXT NOT NULL, " +
                "`key` TEXT NOT NULL, " +
                "`label` TEXT NOT NULL, " +
                "`created_at_ms` INTEGER NOT NULL)",
        )
        exec(
            connection,
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_hidden_items_kind_key` " +
                "ON `hidden_items` (`kind`, `key`)",
        )
    }

    private fun exec(connection: SQLiteConnection, sql: String) {
        connection.prepare(sql).use { statement ->
            while (statement.step()) Unit
        }
    }
}
