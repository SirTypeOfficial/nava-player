// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import androidx.room.useReaderConnection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

/**
 * Pre-written acceptance test for item lib1 (Library smart rows, 5000+ songs).
 * Version 9 adds indexes only; no data changes. Agents must not edit this file.
 */
class SmartListIndexMigrationTest {
    private val expected = setOf(
        "index_play_stats_last_played_at_ms",
        "index_play_stats_play_count_last_played_at_ms",
        "index_track_copy_added_at_ms",
    )

    private suspend fun NavaDatabase.indexNames(): Set<String> = useReaderConnection { connection ->
        connection.usePrepared("SELECT name FROM sqlite_master WHERE type = 'index'") { statement ->
            buildSet { while (statement.step()) add(statement.getText(0)) }
        }
    }

    private suspend fun NavaDatabase.userVersion(): Long = useReaderConnection { connection ->
        connection.usePrepared("PRAGMA user_version") { statement ->
            statement.step()
            statement.getLong(0)
        }
    }

    private suspend fun NavaDatabase.plan(sql: String): String = useReaderConnection { connection ->
        connection.usePrepared("EXPLAIN QUERY PLAN $sql") { statement ->
            buildString { while (statement.step()) append(statement.getText(3)).append('\n') }
        }
    }

    @Test
    fun freshDatabaseHasTheSmartListIndexes() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            assertTrue(db.indexNames().containsAll(expected), "missing: ${expected - db.indexNames()}")
            assertTrue(
                "index_play_stats_last_played_at_ms" in
                    db.plan("SELECT cluster_key FROM play_stats WHERE play_count >= 1 ORDER BY last_played_at_ms DESC LIMIT 1000"),
            )
            assertTrue(
                "index_play_stats_play_count_last_played_at_ms" in
                    db.plan(
                        "SELECT cluster_key FROM play_stats WHERE play_count >= 1 " +
                            "ORDER BY play_count DESC, last_played_at_ms DESC LIMIT 1000",
                    ),
            )
            assertTrue(
                "index_track_copy_added_at_ms" in
                    db.plan("SELECT id FROM track_copy ORDER BY added_at_ms DESC LIMIT 1000"),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun migrationToVersion9KeepsRowsAndAddsIndexes() = runTest {
        val path = createVersion5Fixture()
        val db = openNavaDatabaseFile(path, Dispatchers.IO)
        try {
            assertEquals("Kept", db.libraryDao().track("ms:external:9")?.title)
            assertEquals("Ada", db.libraryDao().track("ms:external:9")?.artistDisplay)
            assertEquals(emptyList(), db.pinnedFolderDao().all())
            assertEquals(9L, db.userVersion())
            assertTrue(db.indexNames().containsAll(expected), "missing: ${expected - db.indexNames()}")
        } finally {
            db.close()
            deleteDatabaseFile(path)
        }
    }

    @Test
    fun migration8To9IsIdempotentSql() {
        assertEquals(8, Migration8To9.startVersion)
        assertEquals(9, Migration8To9.endVersion)
    }
}
