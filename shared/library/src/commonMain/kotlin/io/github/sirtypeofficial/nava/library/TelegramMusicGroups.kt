// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.StoredCopyRow
import io.github.sirtypeofficial.nava.local.TelegramDownloadLocations
import io.github.sirtypeofficial.nava.local.TelegramFolderKind
import io.github.sirtypeofficial.nava.model.DisplayMetadataNormalizer
import io.github.sirtypeofficial.nava.model.TextFold
import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET

data class TelegramMusicGroup(
    val id: String,
    val title: String,
    val count: Int,
    val album: String = "",
    val sourceLabel: String = "",
)

internal data class TelegramPlacement(
    val id: String,
    val artist: String,
    val album: String,
    val sourceLabel: String,
)

internal fun isTelegramSource(sourceKind: String, displayPath: String?, relativeFolder: String?): Boolean {
    if (sourceKind == "telegram") return true
    if (TelegramDownloadLocations.classify(displayPath.orEmpty()) != null) return true
    if (TelegramDownloadLocations.classify(relativeFolder.orEmpty()) != null) return true
    return sourceKind == "telegram_downloaded" && displayPath.isNullOrBlank() && relativeFolder.isNullOrBlank()
}

internal fun localChatIds(rows: List<StoredCopyRow>): Map<String, Long> {
    val links = HashMap<String, Long>()
    for (row in rows) {
        val local = row.localCopyId
        val chat = row.chatId
        if (!local.isNullOrBlank() && chat != null) links[local] = chat
    }
    return links
}

/**
 * One group per artist and album. A folder or chat name is [TelegramMusicGroup.sourceLabel],
 * not the group itself. A cloud row that only mirrors a local file is not counted again.
 * Paths outside a known Telegram tree are omitted, including ordinary Music folders.
 */
internal fun telegramGroups(
    visible: List<StoredCopyRow>,
    allRows: List<StoredCopyRow>,
    titles: Map<Long, String>,
): List<TelegramMusicGroup> {
    val links = localChatIds(allRows)
    val counts = LinkedHashMap<String, Int>()
    val artists = HashMap<String, String>()
    val albums = HashMap<String, String>()
    val sources = HashMap<String, String>()
    for (row in visible) {
        val placed = row.telegramGroupOf(links, titles) ?: continue
        counts[placed.id] = (counts[placed.id] ?: 0) + 1
        artists.putIfAbsent(placed.id, placed.artist)
        albums.putIfAbsent(placed.id, placed.album)
        val previous = sources[placed.id]
        sources[placed.id] = when {
            previous == null -> placed.sourceLabel
            previous != placed.sourceLabel -> ""
            else -> previous
        }
    }
    return counts.map { (id, count) ->
        TelegramMusicGroup(
            id = id,
            title = artists[id].orEmpty(),
            count = count,
            album = albums[id].orEmpty(),
            sourceLabel = sources[id].orEmpty(),
        )
    }.sortedWith(compareBy({ it.title.lowercase() }, { it.album.lowercase() }, { it.id }))
}

internal fun StoredCopyRow.telegramGroupOf(
    links: Map<String, Long>,
    titles: Map<Long, String>,
): TelegramPlacement? {
    if (sourceKind == "telegram" && !localCopyId.isNullOrBlank()) return null
    if (!isTelegramSource(sourceKind, displayPath, relativeFolder)) return null
    val artist = if (artistDisplay == UNKNOWN_CREDIT_BUCKET) {
        artistDisplay
    } else {
        DisplayMetadataNormalizer.clean(artistDisplay)
    }
    val album = if (albumDisplay == UNKNOWN_CREDIT_BUCKET) {
        albumDisplay.orEmpty()
    } else {
        DisplayMetadataNormalizer.clean(albumDisplay.orEmpty())
    }
    val groupId = "artist:${TextFold.fold(artist)}/album:${TextFold.fold(album)}"
    val chat = chatId ?: links[this.id]
    val chatLabel = chat?.let { titles[it]?.trim().orEmpty() }.orEmpty()
    val sourceLabel = chatLabel.ifBlank { telegramFolderLabel(relativeFolder, displayPath) }
    return TelegramPlacement(groupId, artist, album, sourceLabel)
}

internal fun telegramFolderLabel(relativeFolder: String?, displayPath: String?): String {
    val source = TelegramDownloadLocations.classify(displayPath.orEmpty())
        ?: TelegramDownloadLocations.classify(relativeFolder.orEmpty())
    val raw = relativeFolder?.takeIf { it.isNotBlank() } ?: displayPath.orEmpty()
    val segments = raw.split('/', '\\').filter { it.isNotBlank() && !it.contains('.') }
    val leaf = segments.lastOrNull().orEmpty()
    val lower = leaf.lowercase()
    val named = lower.isNotEmpty() &&
        lower != "telegram" &&
        lower != "cache" &&
        lower != "files" &&
        !lower.startsWith("telegram ")
    if (named) return leaf
    return when (source?.folder) {
        TelegramFolderKind.Audio -> "Telegram Audio"
        TelegramFolderKind.Documents -> "Telegram Documents"
        TelegramFolderKind.Files -> "Telegram Files"
        TelegramFolderKind.Music -> "Telegram Music"
        TelegramFolderKind.Download -> "Telegram"
        null -> ""
    }
}
