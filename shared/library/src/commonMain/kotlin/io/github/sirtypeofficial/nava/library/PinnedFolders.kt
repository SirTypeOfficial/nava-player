// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.LibraryDao
import io.github.sirtypeofficial.nava.database.PinnedFolderDao
import io.github.sirtypeofficial.nava.database.PinnedFolderEntity
import io.github.sirtypeofficial.nava.database.StoredCopyRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

enum class PinnedFolderKind {
    Local,
    TelegramGroup,
    ;

    val storage: String
        get() = when (this) {
            Local -> "local"
            TelegramGroup -> "telegram_group"
        }

    companion object {
        fun fromStorage(value: String): PinnedFolderKind? = when (value) {
            "local" -> Local
            "telegram_group" -> TelegramGroup
            else -> null
        }
    }
}

data class PinnedFolder(
    val key: String,
    val kind: PinnedFolderKind,
    val displayName: String,
    val position: Int,
    val pinnedAtMs: Long,
    val albumIds: List<Long> = emptyList(),
    val songCount: Int = 0,
    val parentPath: String = "",
)

/** Parent path under the folder name, so two folders named Music stay distinct. */
fun folderParentLine(path: String): String {
    val normalized = path.trim().replace('\\', '/').trim('/')
    val slash = normalized.lastIndexOf('/')
    return if (slash <= 0) "" else normalized.substring(0, slash)
}

fun normalizePinKey(path: String?): String =
    path?.trim()?.replace('\\', '/')?.trim('/')?.trim().orEmpty()

/** Pins whose folder is still in the visible library. The stored row is kept either way. */
fun shownPinned(pins: List<PinnedFolder>, visibleKeys: Set<String>): List<PinnedFolder> =
    pins.filter { it.key in visibleKeys }

internal fun visiblePinKeys(visible: List<StoredCopyRow>, allRows: List<StoredCopyRow>): Set<String> {
    val folders = visible.map { normalizePinKey(it.relativeFolder) }.filter { it.isNotEmpty() }
    val groups = telegramGroups(visible, allRows, emptyMap()).map { it.id }
    return (folders + groups).toSet()
}

internal data class PinFace(val albumIds: List<Long>, val songCount: Int)

internal fun pinFace(
    visible: List<StoredCopyRow>,
    allRows: List<StoredCopyRow>,
    pin: PinnedFolder,
): PinFace {
    val links = localChatIds(allRows)
    val matched = visible.filter { row ->
        when (pin.kind) {
            PinnedFolderKind.Local -> normalizePinKey(row.relativeFolder) == pin.key
            PinnedFolderKind.TelegramGroup -> row.telegramGroupOf(links, emptyMap())?.id == pin.key
        }
    }
    val seen = LinkedHashSet<Long>()
    for (row in matched) {
        val album = row.mediaStoreAlbumId?.takeIf { it != 0L } ?: continue
        if (seen.add(album) && seen.size == 4) break
    }
    return PinFace(seen.toList(), matched.size)
}

interface PinnedFolderRepository {
    fun observe(): Flow<List<PinnedFolder>>

    /** Pins that still have visible songs. Hidden and excluded folders stay stored and are omitted. */
    fun observeShown(): Flow<List<PinnedFolder>>

    suspend fun pin(key: String, kind: PinnedFolderKind, displayName: String)

    suspend fun unpin(key: String)

    suspend fun reorder(orderedKeys: List<String>)

    suspend fun isPinned(key: String): Boolean
}

class PinnedFolderRepositoryImpl(
    private val dao: PinnedFolderDao,
    private val library: LibraryDao,
    private val clock: () -> Long,
) : PinnedFolderRepository {
    override fun observe(): Flow<List<PinnedFolder>> = dao.observe().map { rows ->
        rows.mapNotNull { it.toPinned() }
    }

    override fun observeShown(): Flow<List<PinnedFolder>> =
        combine(dao.observe(), library.observeCopies()) { rows, copies -> rows to copies }
            .map { (rows, copies) ->
                val hidden = library.hiddenItems()
                val visible = copies.filter { hidden.isEmpty() || !it.excludedBy(hidden) }
                val keys = visiblePinKeys(visible, copies)
                shownPinned(rows.mapNotNull { it.toPinned() }, keys).map { pin ->
                    val face = pinFace(visible, copies, pin)
                    pin.copy(
                        albumIds = face.albumIds,
                        songCount = face.songCount,
                        parentPath = folderParentLine(pin.key),
                    )
                }
            }

    override suspend fun pin(key: String, kind: PinnedFolderKind, displayName: String) {
        val stored = if (kind == PinnedFolderKind.Local) normalizePinKey(key) else key.trim()
        if (stored.isEmpty()) return
        val existing = dao.get(stored)
        dao.upsert(
            PinnedFolderEntity(
                folderKey = stored,
                kind = kind.storage,
                displayName = displayName.trim().ifBlank { stored },
                position = existing?.position ?: (dao.maxPosition() + 1),
                pinnedAt = existing?.pinnedAt ?: clock(),
            ),
        )
    }

    override suspend fun unpin(key: String) {
        val stored = dao.get(key.trim())?.folderKey
            ?: dao.get(normalizePinKey(key))?.folderKey
            ?: return
        dao.delete(stored)
        dao.applyPositions(dao.all().map { it.folderKey })
    }

    override suspend fun reorder(orderedKeys: List<String>) {
        val current = dao.all().map { it.folderKey }
        val known = current.toSet()
        val head = orderedKeys.filter { it in known }.distinct()
        val rest = current.filter { it !in head }
        dao.applyPositions(head + rest)
    }

    override suspend fun isPinned(key: String): Boolean {
        if (dao.get(key.trim()) != null) return true
        val normalized = normalizePinKey(key)
        return normalized.isNotEmpty() && dao.get(normalized) != null
    }
}

private fun PinnedFolderEntity.toPinned(): PinnedFolder? {
    val kind = PinnedFolderKind.fromStorage(kind) ?: return null
    return PinnedFolder(
        key = folderKey,
        kind = kind,
        displayName = displayName,
        position = position,
        pinnedAtMs = pinnedAt,
    )
}
