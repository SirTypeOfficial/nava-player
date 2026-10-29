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

internal fun StoredCopyRow.excludedBy(hidden: List<HiddenItemEntity>): Boolean {
    if (hidden.isEmpty()) return false
    val songs = HashSet<String>()
    val folders = ArrayList<String>(4)
    for (item in hidden) {
        when (item.kind) {
            HIDDEN_KIND_SONG -> songs += item.key
            HIDDEN_KIND_FOLDER -> {
                val key = normalizeHiddenFolder(item.key)
                if (key.isNotEmpty()) folders += key
            }
        }
    }
    if (songs.isNotEmpty() && songKeys().any { it in songs }) return true
    if (folders.isEmpty()) return false
    val folder = normalizeHiddenFolder(relativeFolder.orEmpty())
    if (folder.isEmpty()) return false
    return folders.any { hiddenFolder -> folder == hiddenFolder || folder.startsWith("$hiddenFolder/") }
}

private fun StoredCopyRow.songKeys(): Set<String> = buildSet {
    add(songHiddenKey(mediaStoreId, remoteUniqueId, documentUri, id))
    add("copy:$id")
    add(id)
    if (mediaStoreId != null && mediaStoreId != 0L) add("ms:$mediaStoreId")
    if (!remoteUniqueId.isNullOrBlank()) add("tg:$remoteUniqueId")
    if (!documentUri.isNullOrBlank()) add("uri:$documentUri")
}
