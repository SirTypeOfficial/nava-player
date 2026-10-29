// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.io.File

actual fun createVersion2Fixture(): String {
    val file = File(System.getProperty("java.io.tmpdir"), "nava-v2-${System.nanoTime()}.db")
    if (file.exists()) file.delete()
    val connection = BundledSQLiteDriver().open(file.absolutePath)
    try {
        VERSION_2_SQL.forEach { sql -> exec(connection, sql) }
        exec(connection, "PRAGMA user_version = 2")
        exec(
            connection,
            "INSERT INTO track_copy (" +
                "id, account_scope, title, artist_display, album_display, duration_ms, bitrate_bps, codec, " +
                "lossless, size_bytes, fast_hash, source_kind, cluster_id, manual_preferred, hidden, " +
                "added_at_ms, updated_at_ms, title_folded, artist_folded, album_folded" +
                ") VALUES (" +
                "'ms:external:9', 'device', 'Kept', 'Ada', NULL, 1000, NULL, 'Mp3', " +
                "0, 10, NULL, 'mediaStore', NULL, 0, 0, 5, 5, 'kept', 'ada', '')",
        )
        exec(
            connection,
            "INSERT INTO library_meta (key, value) VALUES ('${LibraryMetaKeys.SCHEMA_NOTE}', 'kept')",
        )
    } finally {
        connection.close()
    }
    return file.absolutePath
}

actual fun createVersion5Fixture(): String {
    val file = File(System.getProperty("java.io.tmpdir"), "nava-v5-${System.nanoTime()}.db")
    if (file.exists()) file.delete()
    val connection = BundledSQLiteDriver().open(file.absolutePath)
    try {
        VERSION_2_SQL.forEach { sql -> exec(connection, sql) }
        Migration2To3.migrate(connection)
        Migration3To4.migrate(connection)
        Migration4To5.migrate(connection)
        exec(connection, "PRAGMA user_version = 5")
        exec(
            connection,
            "INSERT INTO track_copy (" +
                "id, account_scope, title, artist_display, album_display, duration_ms, bitrate_bps, codec, " +
                "lossless, size_bytes, fast_hash, source_kind, cluster_id, manual_preferred, hidden, " +
                "added_at_ms, updated_at_ms, title_folded, artist_folded, album_folded" +
                ") VALUES (" +
                "'ms:external:9', 'device', 'Kept', 'Ada', NULL, 1000, NULL, 'Mp3', " +
                "0, 10, NULL, 'mediaStore', NULL, 0, 0, 5, 5, 'kept', 'ada', '')",
        )
        exec(
            connection,
            "INSERT INTO library_meta (key, value) VALUES ('${LibraryMetaKeys.SCHEMA_NOTE}', 'kept')",
        )
    } finally {
        connection.close()
    }
    return file.absolutePath
}

actual fun deleteDatabaseFile(path: String) {
    File(path).delete()
    File("$path-wal").delete()
    File("$path-shm").delete()
}

private fun exec(connection: SQLiteConnection, sql: String) {
    connection.prepare(sql).use { statement ->
        while (statement.step()) Unit
    }
}

private val VERSION_2_SQL = listOf(
    "CREATE TABLE IF NOT EXISTS `account` (`id` TEXT NOT NULL, `kind` TEXT NOT NULL, `display_name` TEXT NOT NULL, `created_at_ms` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `telegram_chat` (`account_id` TEXT NOT NULL, `chat_id` INTEGER NOT NULL, `title` TEXT NOT NULL, `chat_type` TEXT NOT NULL, `imported` INTEGER NOT NULL, `priority_rank` INTEGER, `last_synced_at_ms` INTEGER, PRIMARY KEY(`account_id`, `chat_id`))",
    "CREATE TABLE IF NOT EXISTS `saf_root` (`id` TEXT NOT NULL, `tree_uri` TEXT NOT NULL, `display_name` TEXT NOT NULL, `added_at_ms` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `duplicate_cluster` (`id` TEXT NOT NULL, `level` TEXT NOT NULL, `preferred_copy_id` TEXT NOT NULL, `preference_source` TEXT NOT NULL, `member_count` INTEGER NOT NULL, `updated_at_ms` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `track_copy` (`id` TEXT NOT NULL, `account_scope` TEXT NOT NULL, `title` TEXT NOT NULL, `artist_display` TEXT NOT NULL, `album_display` TEXT, `duration_ms` INTEGER NOT NULL, `bitrate_bps` INTEGER, `codec` TEXT NOT NULL, `lossless` INTEGER NOT NULL, `size_bytes` INTEGER, `fast_hash` TEXT, `source_kind` TEXT NOT NULL, `cluster_id` TEXT, `manual_preferred` INTEGER NOT NULL, `hidden` INTEGER NOT NULL, `added_at_ms` INTEGER NOT NULL, `updated_at_ms` INTEGER NOT NULL, `title_folded` TEXT NOT NULL DEFAULT '', `artist_folded` TEXT NOT NULL DEFAULT '', `album_folded` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`id`), FOREIGN KEY(`cluster_id`) REFERENCES `duplicate_cluster`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
    "CREATE INDEX IF NOT EXISTS `index_track_copy_cluster_id` ON `track_copy` (`cluster_id`)",
    "CREATE INDEX IF NOT EXISTS `index_track_copy_source_kind` ON `track_copy` (`source_kind`)",
    "CREATE INDEX IF NOT EXISTS `index_track_copy_title` ON `track_copy` (`title`)",
    "CREATE INDEX IF NOT EXISTS `index_track_copy_title_folded` ON `track_copy` (`title_folded`)",
    "CREATE INDEX IF NOT EXISTS `index_track_copy_artist_folded` ON `track_copy` (`artist_folded`)",
    "CREATE INDEX IF NOT EXISTS `index_track_copy_album_folded` ON `track_copy` (`album_folded`)",
    "CREATE TABLE IF NOT EXISTS `telegram_audio` (`copy_id` TEXT NOT NULL, `account_id` TEXT NOT NULL, `chat_id` INTEGER NOT NULL, `message_id` INTEGER NOT NULL, `remote_unique_id` TEXT NOT NULL, `remote_file_id` TEXT NOT NULL, `mime` TEXT, `file_name` TEXT, `caption` TEXT, `message_epoch_sec` INTEGER NOT NULL, `downloaded` INTEGER NOT NULL, `local_path` TEXT, PRIMARY KEY(`copy_id`), FOREIGN KEY(`copy_id`) REFERENCES `track_copy`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_telegram_audio_remote_unique_id` ON `telegram_audio` (`remote_unique_id`)",
    "CREATE INDEX IF NOT EXISTS `index_telegram_audio_account_id_chat_id` ON `telegram_audio` (`account_id`, `chat_id`)",
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_telegram_audio_account_id_chat_id_message_id` ON `telegram_audio` (`account_id`, `chat_id`, `message_id`)",
    "CREATE TABLE IF NOT EXISTS `local_audio` (`copy_id` TEXT NOT NULL, `locator_kind` TEXT NOT NULL, `media_store_id` INTEGER, `volume_name` TEXT, `document_uri` TEXT, `display_path` TEXT NOT NULL, `size_bytes` INTEGER NOT NULL, `mtime_ms` INTEGER NOT NULL, `relative_folder` TEXT NOT NULL, `saf_root_id` TEXT, `media_store_album_id` INTEGER, PRIMARY KEY(`copy_id`), FOREIGN KEY(`copy_id`) REFERENCES `track_copy`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_local_audio_size_bytes` ON `local_audio` (`size_bytes`)",
    "CREATE TABLE IF NOT EXISTS `duplicate_edge` (`copy_lo` TEXT NOT NULL, `copy_hi` TEXT NOT NULL, `level` TEXT NOT NULL, `updated_at_ms` INTEGER NOT NULL, PRIMARY KEY(`copy_lo`, `copy_hi`))",
    "CREATE TABLE IF NOT EXISTS `duplicate_exception` (`copy_lo` TEXT NOT NULL, `copy_hi` TEXT NOT NULL, `created_at_ms` INTEGER NOT NULL, PRIMARY KEY(`copy_lo`, `copy_hi`))",
    "CREATE TABLE IF NOT EXISTS `artist` (`id` TEXT NOT NULL, `display_name` TEXT NOT NULL, `sort_key` TEXT NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_artist_sort_key` ON `artist` (`sort_key`)",
    "CREATE TABLE IF NOT EXISTS `artist_alias` (`alias_key` TEXT NOT NULL, `artist_id` TEXT NOT NULL, PRIMARY KEY(`alias_key`))",
    "CREATE TABLE IF NOT EXISTS `album` (`id` TEXT NOT NULL, `artist_id` TEXT, `display_name` TEXT NOT NULL, `sort_key` TEXT NOT NULL, `year` INTEGER, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_album_sort_key` ON `album` (`sort_key`)",
    "CREATE TABLE IF NOT EXISTS `copy_artist` (`copy_id` TEXT NOT NULL, `artist_id` TEXT NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`copy_id`, `artist_id`), FOREIGN KEY(`copy_id`) REFERENCES `track_copy`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE TABLE IF NOT EXISTS `copy_album` (`copy_id` TEXT NOT NULL, `album_id` TEXT NOT NULL, `disc` INTEGER NOT NULL DEFAULT 1, `track_number` INTEGER, PRIMARY KEY(`copy_id`), FOREIGN KEY(`copy_id`) REFERENCES `track_copy`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE TABLE IF NOT EXISTS `playlist` (`id` TEXT NOT NULL, `kind` TEXT NOT NULL, `title` TEXT NOT NULL, `pinned` INTEGER NOT NULL, `sort_index` INTEGER NOT NULL, `rules_json` TEXT, `created_at_ms` INTEGER NOT NULL, `updated_at_ms` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `playlist_item` (`playlist_id` TEXT NOT NULL, `position` INTEGER NOT NULL, `cluster_id` TEXT, `pinned_copy_id` TEXT NOT NULL, PRIMARY KEY(`playlist_id`, `position`), FOREIGN KEY(`pinned_copy_id`) REFERENCES `track_copy`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_playlist_item_cluster_id` ON `playlist_item` (`cluster_id`)",
    "CREATE INDEX IF NOT EXISTS `index_playlist_item_pinned_copy_id` ON `playlist_item` (`pinned_copy_id`)",
    "CREATE TABLE IF NOT EXISTS `play_stats` (`cluster_id` TEXT NOT NULL, `play_count` INTEGER NOT NULL, `last_played_at_ms` INTEGER, `total_listened_ms` INTEGER NOT NULL, PRIMARY KEY(`cluster_id`))",
    "CREATE TABLE IF NOT EXISTS `playback_queue` (`position` INTEGER NOT NULL, `entry_id` TEXT NOT NULL, `copy_id` TEXT NOT NULL, `origin` TEXT NOT NULL, PRIMARY KEY(`position`))",
    "CREATE TABLE IF NOT EXISTS `playback_state` (`id` INTEGER NOT NULL, `current_index` INTEGER NOT NULL, `position_ms` INTEGER NOT NULL, `shuffle` INTEGER NOT NULL, `repeat_mode` TEXT NOT NULL, `context_label` TEXT, `unshuffled_json` TEXT NOT NULL, `updated_at_ms` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `library_meta` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))",
)
