// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PinnedFolderDao {
    @Query(
        "SELECT * FROM pinned_folders ORDER BY position ASC, pinned_at ASC, folder_key ASC",
    )
    abstract fun observe(): Flow<List<PinnedFolderEntity>>

    @Query(
        "SELECT * FROM pinned_folders ORDER BY position ASC, pinned_at ASC, folder_key ASC",
    )
    abstract suspend fun all(): List<PinnedFolderEntity>

    @Query("SELECT * FROM pinned_folders WHERE folder_key = :key LIMIT 1")
    abstract suspend fun get(key: String): PinnedFolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(row: PinnedFolderEntity)

    @Query("DELETE FROM pinned_folders WHERE folder_key = :key")
    abstract suspend fun delete(key: String)

    @Query("UPDATE pinned_folders SET position = :position WHERE folder_key = :key")
    abstract suspend fun setPosition(key: String, position: Int)

    @Query("SELECT COALESCE(MAX(position), -1) FROM pinned_folders")
    abstract suspend fun maxPosition(): Int

    @Transaction
    open suspend fun applyPositions(keys: List<String>) {
        keys.forEachIndexed { index, key -> setPosition(key, index) }
    }
}
