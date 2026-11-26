// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playback

import io.github.sirtypeofficial.nava.library.ClusterPlayStat
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.NavaDiagnostics
import io.github.sirtypeofficial.nava.player.BuiltQueue
import io.github.sirtypeofficial.nava.player.FolderIds
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueBuilder
import io.github.sirtypeofficial.nava.player.QueueCandidate
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.player.naturalCompare
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.settings.SongSortField
import io.github.sirtypeofficial.nava.ui.library.compareFolderThenFile
import io.github.sirtypeofficial.nava.ui.library.folderCollator
import java.text.Collator
import kotlinx.coroutines.flow.first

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

internal fun songClusterKey(row: LibraryRow): String =
    row.copy.clusterId?.value ?: row.copy.id.value

/** Stats live on the cluster. A copy id is used only when the row has no cluster id. */
internal fun songPlayStat(row: LibraryRow, stats: Map<String, ClusterPlayStat>): ClusterPlayStat? {
    val cluster = row.copy.clusterId?.value
    if (cluster != null) stats[cluster]?.let { return it }
    return stats[row.copy.id.value]
}

internal fun sortedSongs(
    rows: List<LibraryRow>,
    sort: SongSort,
    collator: Collator = folderCollator(),
    stats: Map<String, ClusterPlayStat> = emptyMap(),
): List<LibraryRow> {
    val comparator = Comparator<LibraryRow> { left, right ->
        when (sort.field) {
            SongSortField.PlayCount -> comparePlayStat(left, right, sort.descending, stats) { it?.playCount }
            SongSortField.LastPlayed -> comparePlayStat(left, right, sort.descending, stats) { it?.lastPlayedAtMs }
            else -> {
                val cmp = when (sort.field) {
                    SongSortField.Title -> left.copy.title.compareTo(right.copy.title, ignoreCase = true)
                    SongSortField.Artist -> artistsOf(left).compareTo(artistsOf(right), ignoreCase = true)
                    SongSortField.Album -> left.copy.album.orEmpty().compareTo(right.copy.album.orEmpty(), ignoreCase = true)
                    SongSortField.DateAdded -> left.copy.addedAtEpochMs.compareTo(right.copy.addedAtEpochMs)
                    SongSortField.Duration -> left.copy.durationMs.compareTo(right.copy.durationMs)
                    SongSortField.FileName -> naturalCompare(left.toQueueCandidate().fileName, right.toQueueCandidate().fileName)
                    SongSortField.Folder -> compareFolderThenFile(left, right, collator)
                    SongSortField.PlayCount, SongSortField.LastPlayed -> 0
                }
                if (sort.descending) -cmp else cmp
            }
        }
    }
    return rows.sortedWith(comparator)
}

private fun <T : Comparable<T>> comparePlayStat(
    left: LibraryRow,
    right: LibraryRow,
    descending: Boolean,
    stats: Map<String, ClusterPlayStat>,
    value: (ClusterPlayStat?) -> T?,
): Int {
    val cmp = compareNullsLast(value(songPlayStat(left, stats)), value(songPlayStat(right, stats)), descending)
    if (cmp != 0) return cmp
    return left.copy.title.compareTo(right.copy.title, ignoreCase = true)
}

/** A missing stat stays after every real value, in both directions. */
private fun <T : Comparable<T>> compareNullsLast(left: T?, right: T?, descending: Boolean): Int {
    if (left == null && right == null) return 0
    if (left == null) return 1
    if (right == null) return -1
    val cmp = left.compareTo(right)
    return if (descending) -cmp else cmp
}

/** Rule and library read at the moment of play, not from a value cached when the screen opened. */
internal data class PlaybackLibrary(
    val rule: NextUpRule,
    val songs: List<LibraryRow>,
    val sort: SongSort,
)

internal suspend fun readPlaybackLibrary(
    settings: SettingsRepository,
    repository: LibraryRepository,
    stats: Map<String, ClusterPlayStat> = emptyMap(),
): PlaybackLibrary {
    val rule = NextUpRule.fromKey(settings.nextUpRule.first())
    val hide = settings.hideDuplicates.first()
    val sort = settings.songSort.first()
    val all = repository.observeSongs().first().let { songs ->
        if (hide) songs.filter { it.isPreferred } else songs
    }
    return PlaybackLibrary(rule, sortedSongs(all, sort, stats = stats), sort)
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
    if (rule != NextUpRule.SameContext && built.ids.size == 1 && visible.size > 1) {
        NavaDiagnostics.warn("NXT01", "next up ${rule.name} found only the tapped song")
    }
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
