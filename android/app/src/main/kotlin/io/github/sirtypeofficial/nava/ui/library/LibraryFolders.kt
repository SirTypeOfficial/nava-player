// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.player.naturalCompare
import io.github.sirtypeofficial.nava.settings.FolderSort
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.normalizeFolder
import io.github.sirtypeofficial.nava.settings.parentFolder
import io.github.sirtypeofficial.nava.settings.scanAccepts
import io.github.sirtypeofficial.nava.settings.normalized
import io.github.sirtypeofficial.nava.ui.settings.collapseParentSegments
import io.github.sirtypeofficial.nava.ui.settings.folderDisplayName
import io.github.sirtypeofficial.nava.ui.settings.shortenFolderPath
import java.text.Collator
import java.util.Locale

data class FolderCover(
    val albumId: Long? = null,
    val mediaStoreId: Long? = null,
)

const val TELEGRAM_SECTION_ID: String = "nava-telegram"

data class LibraryFolder(
    val path: String,
    val name: String,
    val songCount: Int,
    val newestAddedMs: Long,
    val covers: List<FolderCover>,
)

internal fun songFolder(row: LibraryRow): String {
    val direct = normalizeFolder(row.folder)
    if (direct.isNotEmpty()) return direct
    return parentFolder(row.locatorSummary)
}

internal fun songFileName(row: LibraryRow): String {
    val path = row.locatorSummary
    return path.substringAfterLast('/').substringAfterLast('\\')
        .ifBlank { row.copy.title.ifBlank { row.copy.id.value } }
}

/** Include/exclude rules only. Duration is already applied by the scan that stored the song. */
internal fun folderVisible(folder: String, filter: LibraryScanFilter): Boolean {
    val rules = filter.normalized()
    return scanAccepts(rules.minDuration.millis, folder, rules)
}

internal fun aggregateFolders(rows: List<LibraryRow>, filter: LibraryScanFilter): List<LibraryFolder> {
    val grouped = LinkedHashMap<String, MutableList<LibraryRow>>()
    for (row in rows) {
        val folder = songFolder(row)
        if (folder.isEmpty() || !folderVisible(folder, filter)) continue
        grouped.getOrPut(folder) { mutableListOf() }.add(row)
    }
    return grouped.map { (path, songs) ->
        val short = shortenFolderPath(path)
        LibraryFolder(
            path = path,
            name = folderDisplayName(short, internalLabel = "").ifBlank { short.name.ifBlank { path } },
            songCount = songs.size,
            newestAddedMs = songs.maxOf { it.copy.addedAtEpochMs },
            covers = folderCovers(songs),
        )
    }
}

internal fun folderCovers(songs: List<LibraryRow>): List<FolderCover> {
    val seen = LinkedHashSet<Long>()
    val covers = ArrayList<FolderCover>(4)
    for (song in songs) {
        val album = song.mediaStoreAlbumId?.takeIf { it != 0L } ?: continue
        if (seen.add(album)) covers += FolderCover(albumId = album)
        if (covers.size == 4) return covers
    }
    if (covers.isNotEmpty()) return covers
    val media = songs.firstNotNullOfOrNull { it.mediaStoreId?.takeIf { it != 0L } } ?: return emptyList()
    return listOf(FolderCover(mediaStoreId = media))
}

internal fun folderSecondary(path: String, internalLabel: String): String {
    val short = shortenFolderPath(path)
    return collapseParentSegments(short.parents, if (short.rootedAtInternalStorage) internalLabel else null)
}

internal fun folderGroupTitle(folder: String, internalLabel: String): String {
    if (folder.isEmpty()) return ""
    return folderDisplayName(shortenFolderPath(folder), internalLabel)
}

internal fun folderCollator(locale: Locale = Locale.getDefault()): Collator =
    Collator.getInstance(locale).apply { strength = Collator.SECONDARY }

internal fun sortFolders(
    folders: List<LibraryFolder>,
    sort: FolderSort,
    collator: Collator,
): List<LibraryFolder> {
    val byName = Comparator<LibraryFolder> { left, right ->
        val name = collator.compare(left.name, right.name)
        if (name != 0) name else left.path.compareTo(right.path)
    }
    return when (sort) {
        FolderSort.NameAsc -> folders.sortedWith(byName)
        FolderSort.NameDesc -> folders.sortedWith(byName.reversed())
        FolderSort.SongCount -> folders.sortedWith(
            compareByDescending<LibraryFolder> { it.songCount }.then(byName),
        )
        FolderSort.RecentlyAdded -> folders.sortedWith(
            compareByDescending<LibraryFolder> { it.newestAddedMs }.then(byName),
        )
    }
}

internal fun compareFolderThenFile(left: LibraryRow, right: LibraryRow, collator: Collator): Int {
    val folders = collator.compare(songFolder(left), songFolder(right))
    if (folders != 0) return folders
    return naturalCompare(songFileName(left), songFileName(right))
}

internal fun compareFileName(left: LibraryRow, right: LibraryRow): Int =
    naturalCompare(songFileName(left), songFileName(right))

internal fun startsFolderGroup(previous: LibraryRow?, current: LibraryRow, atStart: Boolean): Boolean {
    if (previous == null) return atStart
    return songFolder(previous) != songFolder(current)
}
