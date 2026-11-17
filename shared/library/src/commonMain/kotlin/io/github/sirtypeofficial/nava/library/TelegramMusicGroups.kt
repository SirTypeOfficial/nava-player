// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.StoredCopyRow
import io.github.sirtypeofficial.nava.local.TelegramDownloadLocations
import io.github.sirtypeofficial.nava.local.TelegramFolderKind

data class TelegramMusicGroup(
    val id: String,
    val title: String,
    val count: Int,
)

internal fun isTelegramSource(sourceKind: String, displayPath: String?, relativeFolder: String?): Boolean {
    if (sourceKind == "telegram" || sourceKind == "telegram_downloaded") return true
    if (TelegramDownloadLocations.classify(displayPath.orEmpty()) != null) return true
    return TelegramDownloadLocations.classify(relativeFolder.orEmpty()) != null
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
 * One group per chat title when a Telegram message is known for the file.
 * Otherwise the Telegram download subfolder (Telegram Audio, Documents, and so on).
 * A Telegram row that is only the cloud copy of a local file is not counted again.
 */
internal fun telegramGroups(
    visible: List<StoredCopyRow>,
    allRows: List<StoredCopyRow>,
    titles: Map<Long, String>,
): List<TelegramMusicGroup> {
    val links = localChatIds(allRows)
    val counts = LinkedHashMap<String, Int>()
    val labels = HashMap<String, String>()
    for (row in visible) {
        if (row.sourceKind == "telegram" && !row.localCopyId.isNullOrBlank()) continue
        val placed = row.telegramGroupOf(links, titles) ?: continue
        counts[placed.first] = (counts[placed.first] ?: 0) + 1
        labels[placed.first] = placed.second
    }
    return counts.map { (id, count) -> TelegramMusicGroup(id, labels[id].orEmpty(), count) }
        .sortedWith(compareBy({ it.title.lowercase() }, { it.id }))
}

internal fun StoredCopyRow.telegramGroupOf(
    links: Map<String, Long>,
    titles: Map<Long, String>,
): Pair<String, String>? {
    if (sourceKind == "telegram" && !localCopyId.isNullOrBlank()) return null
    val chat = chatId ?: links[id]
    val chatTitle = chat?.let { titles[it] }?.trim().orEmpty()
    if (chat != null && chatTitle.isNotEmpty()) return "chat:$chat" to chatTitle
    val folderChat = chatNameFromFolder(relativeFolder, displayPath)
    if (folderChat != null) return "folder-chat:$folderChat" to folderChat
    val folder = telegramSubfolderId(this)
    if (folder != null) return "folder:$folder" to folder
    if (sourceKind == "telegram" || sourceKind == "telegram_downloaded") return "folder:other" to "other"
    return null
}

internal fun chatNameFromFolder(relativeFolder: String?, displayPath: String?): String? {
    val raw = relativeFolder?.takeIf { it.isNotBlank() } ?: displayPath.orEmpty()
    val segments = raw.split('/', '\\').filter { it.isNotBlank() }
    if (segments.isEmpty()) return null
    val last = segments.last()
    val extension = last.substringAfterLast('.', "")
    val name = if ('.' in last && extension.length in 1..5 && extension.none { it.isWhitespace() }) {
        segments.getOrNull(segments.lastIndex - 1).orEmpty()
    } else {
        last
    }
    val lower = name.lowercase()
    if (lower.isEmpty() || lower == "telegram" || lower == "music" || lower == "download" || lower == "downloads") {
        return null
    }
    if (lower.startsWith("telegram ")) return null
    return name
}

private fun telegramSubfolderId(row: StoredCopyRow): String? {
    val source = TelegramDownloadLocations.classify(row.displayPath.orEmpty())
        ?: TelegramDownloadLocations.classify(row.relativeFolder.orEmpty())
        ?: return null
    return when (source.folder) {
        TelegramFolderKind.Audio -> "audio"
        TelegramFolderKind.Documents -> "documents"
        TelegramFolderKind.Files -> "files"
        TelegramFolderKind.Music -> "music"
        TelegramFolderKind.Download -> "download"
    }
}
