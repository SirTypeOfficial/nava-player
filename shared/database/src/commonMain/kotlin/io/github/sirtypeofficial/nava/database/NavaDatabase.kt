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

internal const val FAVORITES_PLAYLIST_ID: String = "playlist:favorites"

object LibraryMetaKeys {
    const val MEDIASTORE_GENERATION: String = "mediastore_generation"
    const val LAST_LOCAL_SCAN_MS: String = "last_local_scan_ms"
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
        PlaylistItemEntity::class,
        PlayStatsEntity::class,
        PlaybackQueueEntity::class,
        PlaybackStateEntity::class,
        LibraryMetaEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
@ConstructedBy(NavaDatabaseConstructor::class)
abstract class NavaDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object NavaDatabaseConstructor : RoomDatabaseConstructor<NavaDatabase> {
    override fun initialize(): NavaDatabase
}

internal object FavoritesSeed : RoomDatabase.Callback() {
    override fun onCreate(connection: SQLiteConnection) {
        exec(
            connection,
            "INSERT INTO playlist (" +
                "id, kind, title, pinned, sort_index, rules_json, created_at_ms, updated_at_ms" +
                ") VALUES (" +
                "'$FAVORITES_PLAYLIST_ID', 'favorites', 'Favorites', 1, 0, NULL, 0, 0)",
        )
        exec(
            connection,
            "INSERT INTO library_meta (key, value) VALUES ('${LibraryMetaKeys.SCHEMA_NOTE}', 'v1')",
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
