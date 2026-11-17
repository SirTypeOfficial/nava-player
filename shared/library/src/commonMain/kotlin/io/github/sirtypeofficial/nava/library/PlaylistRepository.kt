// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.map
import io.github.sirtypeofficial.nava.database.PlaylistDao
import io.github.sirtypeofficial.nava.model.DisplayMetadataNormalizer
import io.github.sirtypeofficial.nava.database.PlaylistEntity
import io.github.sirtypeofficial.nava.database.PlaylistEntryEntity
import io.github.sirtypeofficial.nava.database.PlaylistEntryRow
import io.github.sirtypeofficial.nava.database.PlaylistSummaryRow
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.PlaylistId
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

data class UserPlaylist(
    val id: PlaylistId,
    val name: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val entryCount: Int,
)

data class PlaylistTrack(
    val position: Int,
    val clusterKey: String,
    val copyId: CopyId,
    val locator: String,
    val title: String?,
    val durationMs: Long?,
    val mediaStoreAlbumId: Long? = null,
    val mediaStoreId: Long? = null,
)

data class PlaylistDetail(
    val id: PlaylistId,
    val name: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val entries: List<PlaylistTrack>,
)

data class M3uImportResult(
    val matched: List<M3uCopy>,
    val skipped: Int,
    val playlistId: PlaylistId?,
) {
    val isError: Boolean get() = matched.isEmpty()
}

interface PlaylistRepository {
    suspend fun create(name: String): PlaylistId
    suspend fun rename(id: PlaylistId, name: String)
    suspend fun delete(id: PlaylistId)
    suspend fun addCopies(id: PlaylistId, copyIds: List<CopyId>): Int
    suspend fun removeAt(id: PlaylistId, position: Int)
    suspend fun move(id: PlaylistId, from: Int, to: Int)
    fun observeAll(): Flow<List<UserPlaylist>>
    fun observe(id: PlaylistId): Flow<PlaylistDetail?>
    fun observeMeta(id: PlaylistId): Flow<UserPlaylist?>
    fun pagedTracks(id: PlaylistId): Flow<PagingData<PlaylistTrack>>
    suspend fun tracks(id: PlaylistId): List<PlaylistTrack>
    suspend fun trackIds(id: PlaylistId): List<CopyId>
    suspend fun importM3u(name: String, text: String): M3uImportResult
    suspend fun exportM3u(id: PlaylistId): String
}

class PlaylistRepositoryImpl(
    private val dao: PlaylistDao,
    private val clock: () -> Long,
) : PlaylistRepository {
    override suspend fun create(name: String): PlaylistId {
        val cleaned = clean(name)
        val now = clock()
        val id = Uuid.random().toString()
        dao.insertPlaylist(PlaylistEntity(id, cleaned, now, now))
        return PlaylistId(id)
    }

    override suspend fun rename(id: PlaylistId, name: String) {
        dao.rename(id.value, clean(name), clock())
    }

    override suspend fun delete(id: PlaylistId) {
        dao.deletePlaylist(id.value)
    }

    override suspend fun addCopies(id: PlaylistId, copyIds: List<CopyId>): Int {
        val existing = dao.entries(id.value)
        val keys = existing.map { it.clusterKey }.toMutableSet()
        var position = (existing.maxOfOrNull { it.position } ?: -1) + 1
        var added = 0
        copyIds.forEach { copyId ->
            val row = dao.copyForPlaylist(copyId.value) ?: return@forEach
            if (!keys.add(row.clusterKey)) return@forEach
            val locator = M3uCodec.locationOf(row.sourceKind, row.path, row.remoteUniqueId) ?: row.copyId
            val inserted = dao.insertEntry(
                PlaylistEntryEntity(id.value, position, row.clusterKey, row.copyId, locator),
            )
            if (inserted == -1L) return@forEach
            position += 1
            added += 1
        }
        if (added > 0) dao.touch(id.value, clock())
        return added
    }

    override suspend fun removeAt(id: PlaylistId, position: Int) {
        val rows = dao.entries(id.value).sortedBy { it.position }
        if (rows.none { it.position == position }) return
        val kept = rows.filterNot { it.position == position }
        dao.replaceEntries(id.value, kept.mapIndexed { index, row -> row.copy(position = index) })
        dao.touch(id.value, clock())
    }

    override suspend fun move(id: PlaylistId, from: Int, to: Int) {
        val rows = dao.entries(id.value).sortedBy { it.position }
        val fromIndex = rows.indexOfFirst { it.position == from }
        val toIndex = rows.indexOfFirst { it.position == to }
        if (fromIndex < 0 || toIndex < 0 || fromIndex == toIndex) return
        val mutable = rows.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        dao.replaceEntries(id.value, mutable.mapIndexed { index, row -> row.copy(position = index) })
        dao.touch(id.value, clock())
    }

    override fun observeAll(): Flow<List<UserPlaylist>> =
        dao.observePlaylists().map { rows -> rows.map { it.toPlaylist() } }

    override fun observeMeta(id: PlaylistId): Flow<UserPlaylist?> =
        dao.observePlaylist(id.value).map { playlist ->
            playlist?.let {
                UserPlaylist(
                    id = PlaylistId(it.id),
                    name = it.name,
                    createdAtMs = it.createdAtMs,
                    updatedAtMs = it.updatedAtMs,
                    entryCount = 0,
                )
            }
        }

    override fun pagedTracks(id: PlaylistId): Flow<PagingData<PlaylistTrack>> =
        Pager(
            config = LibraryPaging.config,
            pagingSourceFactory = { dao.entriesPaging(id.value) },
        ).flow.map { page -> page.map { row: PlaylistEntryRow -> row.toTrack() } }

    override suspend fun tracks(id: PlaylistId): List<PlaylistTrack> =
        dao.entryRows(id.value).map { it.toTrack() }

    override suspend fun trackIds(id: PlaylistId): List<CopyId> =
        dao.entryCopyIds(id.value).map(::CopyId)

    override fun observe(id: PlaylistId): Flow<PlaylistDetail?> =
        dao.observePlaylist(id.value).flatMapLatest { playlist ->
            if (playlist == null) {
                flowOf(null)
            } else {
                dao.observeEntries(playlist.id).map { rows ->
                    PlaylistDetail(
                        id = PlaylistId(playlist.id),
                        name = playlist.name,
                        createdAtMs = playlist.createdAtMs,
                        updatedAtMs = playlist.updatedAtMs,
                        entries = rows.map { it.toTrack() },
                    )
                }
            }
        }

    override suspend fun importM3u(name: String, text: String): M3uImportResult {
        val cleaned = clean(name)
        val library = dao.m3uCopies().mapNotNull { row ->
            val location = M3uCodec.locationOf(row.sourceKind, row.path, row.remoteUniqueId) ?: return@mapNotNull null
            M3uCopy(row.copyId, row.clusterKey, row.title, row.durationMs, location)
        }
        val parsed = M3uCodec.import(text, library)
        if (parsed.matched.isEmpty()) return M3uImportResult(parsed.matched, parsed.skipped, null)
        val id = create(cleaned)
        val keys = mutableSetOf<String>()
        val entities = mutableListOf<PlaylistEntryEntity>()
        parsed.matched.forEach { row ->
            if (!keys.add(row.clusterKey)) return@forEach
            entities += PlaylistEntryEntity(id.value, entities.size, row.clusterKey, row.copyId, row.location)
        }
        dao.replaceEntries(id.value, entities)
        return M3uImportResult(parsed.matched, parsed.skipped, id)
    }

    override suspend fun exportM3u(id: PlaylistId): String {
        val copies = dao.m3uCopies().associateBy { it.copyId }
        val rows = dao.entries(id.value).sortedBy { it.position }.map { entry ->
            val copy = copies[entry.copyId]
            M3uCopy(
                copyId = entry.copyId,
                clusterKey = entry.clusterKey,
                title = DisplayMetadataNormalizer.present(copy?.title, null, null, copy?.path).title
                    .ifBlank { entry.locator },
                durationMs = copy?.durationMs ?: 0L,
                location = entry.locator,
            )
        }
        return M3uCodec.export(rows)
    }

    private fun clean(name: String): String {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Playlist name is blank" }
        return trimmed
    }
}

private fun PlaylistSummaryRow.toPlaylist(): UserPlaylist = UserPlaylist(
    id = PlaylistId(id),
    name = name,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
    entryCount = entryCount,
)

private fun PlaylistEntryRow.toTrack(): PlaylistTrack = PlaylistTrack(
    position = position,
    clusterKey = clusterKey,
    copyId = CopyId(copyId),
    locator = locator,
    title = title,
    durationMs = durationMs,
    mediaStoreAlbumId = mediaStoreAlbumId,
    mediaStoreId = mediaStoreId,
)
