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
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.TrackCollator
import io.github.sirtypeofficial.nava.library.collationKey
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.ui.library.folderCollator
import io.github.sirtypeofficial.nava.ui.library.orderByTracks
import io.github.sirtypeofficial.nava.ui.library.toListSort
import io.github.sirtypeofficial.nava.ui.library.toSortable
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
    val trackCollator = TrackCollator { left, right ->
        collator.compare(collationKey(left), collationKey(right))
    }
    return orderByTracks(rows, sort.toListSort(), trackCollator) { row -> row.toSortable(stats) }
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

