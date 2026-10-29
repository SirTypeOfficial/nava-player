// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playback

import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.player.BuiltQueue
import io.github.sirtypeofficial.nava.player.FolderIds
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueBuilder
import io.github.sirtypeofficial.nava.player.QueueCandidate
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.player.naturalCompare
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.settings.SongSortField
import io.github.sirtypeofficial.nava.ui.library.compareFolderThenFile
import io.github.sirtypeofficial.nava.ui.library.folderCollator
import java.text.Collator

internal fun LibraryRow.toQueueCandidate(): QueueCandidate {
    val path = locatorSummary
    val fileName = path.substringAfterLast('/').ifBlank { copy.title.ifBlank { copy.id.value } }
    val folder = path.substringBeforeLast('/', "")
    val folderKey = if (folder.isEmpty()) null else FolderIds.hash(folder)
    val album = copy.album
    val albumKey = when {
        mediaStoreAlbumId != null && mediaStoreAlbumId != 0L -> "ms:$mediaStoreAlbumId"
        !album.isNullOrBlank() -> "name:${album.lowercase()}"
        else -> null
    }
    return QueueCandidate(
        id = copy.id.value,
        albumKey = albumKey,
        folderKey = folderKey,
        fileName = fileName,
    )
}

internal fun sortedSongs(
    rows: List<LibraryRow>,
    sort: SongSort,
    collator: Collator = folderCollator(),
): List<LibraryRow> {
    val comparator = Comparator<LibraryRow> { left, right ->
        val cmp = when (sort.field) {
            SongSortField.Title -> left.copy.title.compareTo(right.copy.title, ignoreCase = true)
            SongSortField.Artist -> artistsOf(left).compareTo(artistsOf(right), ignoreCase = true)
            SongSortField.Album -> left.copy.album.orEmpty().compareTo(right.copy.album.orEmpty(), ignoreCase = true)
            SongSortField.DateAdded -> left.copy.addedAtEpochMs.compareTo(right.copy.addedAtEpochMs)
            SongSortField.Duration -> left.copy.durationMs.compareTo(right.copy.durationMs)
            SongSortField.FileName -> naturalCompare(left.toQueueCandidate().fileName, right.toQueueCandidate().fileName)
            SongSortField.Folder -> compareFolderThenFile(left, right, collator)
        }
        if (sort.descending) -cmp else cmp
    }
    return rows.sortedWith(comparator)
}

internal fun PlayerController.playVisible(
    visible: List<LibraryRow>,
    index: Int,
    rule: NextUpRule,
    context: QueueContext,
    library: List<LibraryRow> = visible,
    shuffle: Boolean = false,
) {
    val tapped = visible.getOrNull(index) ?: return
    val built: BuiltQueue = QueueBuilder.build(
        tapped = tapped.toQueueCandidate(),
        visible = visible.map { it.toQueueCandidate() },
        rule = rule,
        library = library.map { it.toQueueCandidate() },
    )
    play(
        PlayRequest(
            copyIds = built.ids.map(::CopyId),
            startIndex = built.startIndex,
            contextLabel = when (context) {
                is QueueContext.Library -> "library"
                is QueueContext.Album -> context.albumId
                is QueueContext.Artist -> context.artistId
                is QueueContext.Playlist -> context.id
                is QueueContext.Folder -> null
                is QueueContext.SearchResults -> null
            },
            shuffle = shuffle,
            context = context,
        ),
    )
}

private fun artistsOf(row: LibraryRow): String = row.copy.artists.joinToString()
