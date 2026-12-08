// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.HiddenItemEntity
import io.github.sirtypeofficial.nava.database.StoredCopyRow

const val HIDDEN_KIND_FOLDER: String = "FOLDER"
const val HIDDEN_KIND_SONG: String = "SONG"

data class HiddenItem(
    val id: Long,
    val kind: String,
    val key: String,
    val label: String,
    val createdAtMs: Long,
)

fun normalizeHiddenFolder(path: String): String = path.trim().replace('\\', '/').trim('/')

/** Stable song key: MediaStore id, Telegram file unique id, content URI, then the copy id. */
fun songHiddenKey(
    mediaStoreId: Long?,
    remoteUniqueId: String?,
    documentUri: String?,
    copyId: String,
): String {
    if (mediaStoreId != null && mediaStoreId != 0L) return "ms:$mediaStoreId"
    if (!remoteUniqueId.isNullOrBlank()) return "tg:$remoteUniqueId"
    if (!documentUri.isNullOrBlank()) return "uri:$documentUri"
    return "copy:$copyId"
}

internal fun HiddenItemEntity.toItem(): HiddenItem = HiddenItem(id, kind, key, label, createdAtMs)

/**
 * One index for a hide pass. Built once, then each row is tested without allocating a key set.
 */
internal class HiddenKeyIndex(items: List<HiddenItemEntity>) {
    private val songs = HashSet<String>(items.size)
    private val folders = ArrayList<String>(4)

    init {
        for (item in items) {
            when (item.kind) {
                HIDDEN_KIND_SONG -> songs.add(item.key)
                HIDDEN_KIND_FOLDER -> {
                    val key = normalizeHiddenFolder(item.key)
                    if (key.isNotEmpty()) folders.add(key)
                }
            }
        }
    }

    fun excludes(row: StoredCopyRow): Boolean {
        if (songs.isNotEmpty() && row.matchesHiddenSong(songs)) return true
        if (folders.isEmpty()) return false
        val folder = normalizeHiddenFolder(row.relativeFolder.orEmpty())
        if (folder.isEmpty()) return false
        for (hiddenFolder in folders) {
            if (folder == hiddenFolder || folder.startsWith("$hiddenFolder/")) return true
        }
        return false
    }
}

internal fun List<StoredCopyRow>.excluding(index: HiddenKeyIndex): List<StoredCopyRow> {
    val kept = ArrayList<StoredCopyRow>(size)
    for (row in this) {
        if (!index.excludes(row)) kept.add(row)
    }
    return kept
}

internal fun StoredCopyRow.excludedBy(hidden: List<HiddenItemEntity>): Boolean {
    if (hidden.isEmpty()) return false
    return HiddenKeyIndex(hidden).excludes(this)
}

private fun StoredCopyRow.matchesHiddenSong(songs: Set<String>): Boolean {
    if (songHiddenKey(mediaStoreId, remoteUniqueId, documentUri, id) in songs) return true
    if ("copy:$id" in songs) return true
    if (id in songs) return true
    if (mediaStoreId != null && mediaStoreId != 0L && "ms:$mediaStoreId" in songs) return true
    if (!remoteUniqueId.isNullOrBlank() && "tg:$remoteUniqueId" in songs) return true
    if (!documentUri.isNullOrBlank() && "uri:$documentUri" in songs) return true
    return false
}
