// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET

internal const val HOME_SHELF_LIMIT = 12
internal const val HOME_MIX_LIMIT = 4
internal const val HOME_MIX_TRACKS = 25
internal const val HOME_MOST_PLAYED_WINDOW_MS = 30L * 24 * 60 * 60 * 1000

enum class Greeting {
    Morning,
    Afternoon,
    Evening,
    Night,
}

enum class HomeShelfKind {
    ContinueListening,
    PinnedFolders,
    RecentlyPlayed,
    NewFromTelegram,
    RecentlyAdded,
    MostPlayed,
    Mixes,
    NotHeard,
}

data class HomeTrack(
    val copyId: String,
    val clusterKey: String,
    val title: String,
    val artistName: String,
    val artistId: String?,
    val albumId: String?,
    val albumTitle: String?,
    val genre: String?,
    val addedAtMs: Long,
    val playCount: Int,
    val lastPlayedAtMs: Long?,
    val favoritedAtMs: Long?,
    val mediaStoreAlbumId: Long?,
    val telegram: Boolean,
    val folder: String = "",
    val preferred: Boolean = true,
    val mediaStoreId: Long? = null,
)

data class HomeAlbum(
    val id: String,
    val title: String,
    val artistName: String?,
    val mediaStoreAlbumId: Long?,
)

data class HomePlaylistInput(
    val id: String,
    val name: String,
    val updatedAtMs: Long,
    val clusterKeys: Set<String>,
)

data class HomePlay(
    val clusterKey: String,
    val atMs: Long,
)

data class HomeInput(
    val tracks: List<HomeTrack>,
    val albums: List<HomeAlbum>,
    val playlists: List<HomePlaylistInput>,
    val plays: List<HomePlay>,
    val nowMs: Long,
    val pinned: List<PinnedFolder> = emptyList(),
)

sealed interface HomeItem {
    val key: String

    data class Track(
        override val key: String,
        val copyId: String,
        val clusterKey: String,
        val title: String,
        val subtitle: String,
        val mediaStoreAlbumId: Long?,
        val telegram: Boolean,
        val albumLibraryId: String? = null,
        val artistLibraryId: String? = null,
        val mediaStoreId: Long? = null,
    ) : HomeItem

    data class Album(
        override val key: String,
        val albumId: String,
        val title: String,
        val subtitle: String?,
        val mediaStoreAlbumId: Long?,
    ) : HomeItem

    data class Playlist(
        override val key: String,
        val playlistId: String?,
        val smartRoute: String?,
        val title: String,
        val mediaStoreAlbumId: Long?,
    ) : HomeItem

    data class Mix(
        override val key: String,
        val artistId: String?,
        val artistName: String,
        val copyIds: List<String>,
        val mediaStoreAlbumId: Long?,
    ) : HomeItem

    data class Folder(
        override val key: String,
        val folderKey: String,
        val kind: PinnedFolderKind,
        val title: String,
        val albumIds: List<Long>,
        val songCount: Int = 0,
        val parentPath: String = "",
    ) : HomeItem

    data class Resume(
        override val key: String,
        val title: String,
        val subtitle: String,
        val copyIds: List<String>,
        val startIndex: Int,
        val mediaStoreAlbumId: Long?,
        val mediaStoreId: Long? = null,
    ) : HomeItem
}

data class HomeShelf(
    val kind: HomeShelfKind,
    val key: String,
    val items: List<HomeItem>,
)

data class HomeModel(
    val greeting: Greeting,
    val shelves: List<HomeShelf>,
    val accentAlbumId: Long?,
)

fun localHour(epochMs: Long, offsetMinutes: Int): Int {
    val day = 86_400_000L
    val local = epochMs + offsetMinutes * 60_000L
    val mod = local % day
    val positive = if (mod < 0) mod + day else mod
    return (positive / 3_600_000L).toInt()
}

fun greetingFor(hour: Int): Greeting = when (hour) {
    in 5..11 -> Greeting.Morning
    in 12..16 -> Greeting.Afternoon
    in 17..21 -> Greeting.Evening
    else -> Greeting.Night
}

fun buildHome(rawInput: HomeInput, hour: Int): HomeModel {
    val input = rawInput.withoutUnknownBuckets()
    val now = input.nowMs
    val tracks = dedupeHomeShelf(
        rows = input.tracks.filter { it.addedAtMs <= now },
        limit = Int.MAX_VALUE,
        sumPlayCounts = true,
        id = { it.copyId },
        clusterKey = { it.clusterKey },
        preferred = { it.preferred },
        atMs = { it.lastPlayedAtMs ?: it.addedAtMs },
        playCount = { it.playCount },
        withPlayCount = { track, count -> track.copy(playCount = count) },
    )
    val window = windowCounts(input.plays, now)
    val recent = recentlyPlayed(tracks, now)
    val most = mostPlayed(tracks, window, now)
    val added = tracks.sortedWith(byAdded)
    val shelves = listOfNotNull(
        continueListening(tracks, input),
        pinnedShelf(input.pinned, tracks),
        trackShelf(HomeShelfKind.RecentlyPlayed, "recently-played", recent),
        trackShelf(HomeShelfKind.NewFromTelegram, "new-telegram", added.filter { it.telegram }),
        trackShelf(HomeShelfKind.RecentlyAdded, "recently-added", added.filter { !it.telegram }),
        trackShelf(HomeShelfKind.MostPlayed, "most-played", most),
        mixShelf(tracks, window),
        notHeard(tracks, now),
    )
    return HomeModel(
        greeting = greetingFor(hour),
        shelves = shelves,
        accentAlbumId = shelves.firstNotNullOfOrNull { shelf ->
            shelf.items.firstNotNullOfOrNull { it.artworkId() }
        },
    )
}

private val byAdded = compareByDescending<HomeTrack> { it.addedAtMs }.thenBy { it.copyId }

private fun windowCounts(plays: List<HomePlay>, now: Long): Map<String, Int> {
    val start = now - HOME_MOST_PLAYED_WINDOW_MS
    return plays
        .filter { it.atMs in start..now }
        .groupingBy { it.clusterKey }
        .eachCount()
}

private fun recentlyPlayed(tracks: List<HomeTrack>, now: Long): List<HomeTrack> =
    tracks.mapNotNull { track ->
        val at = track.lastPlayedAtMs?.takeIf { it <= now } ?: return@mapNotNull null
        at to track
    }.sortedWith(compareByDescending<Pair<Long, HomeTrack>> { it.first }.thenBy { it.second.copyId })
        .map { it.second }

private fun mostPlayed(
    tracks: List<HomeTrack>,
    window: Map<String, Int>,
    now: Long,
): List<HomeTrack> {
    val inWindow = tracks.mapNotNull { track ->
        val count = window[track.clusterKey] ?: 0
        if (count == 0) null else count to track
    }
    return if (inWindow.isNotEmpty()) {
        inWindow.sortedWith(
            compareByDescending<Pair<Int, HomeTrack>> { it.first }
                .thenByDescending { it.second.lastPlayedAtMs ?: 0L }
                .thenBy { it.second.copyId },
        ).map { it.second }
    } else {
        tracks.filter { it.playCount > 0 && (it.lastPlayedAtMs ?: 0L) <= now }
            .sortedWith(
                compareByDescending<HomeTrack> { it.playCount }
                    .thenByDescending { it.lastPlayedAtMs ?: 0L }
                    .thenBy { it.copyId },
            )
    }
}

private fun continueListening(tracks: List<HomeTrack>, input: HomeInput): HomeShelf? {
    val latest = tracks
        .mapNotNull { track ->
            val at = track.lastPlayedAtMs?.takeIf { it <= input.nowMs } ?: return@mapNotNull null
            at to track
        }
        .maxWithOrNull(compareBy<Pair<Long, HomeTrack>> { it.first }.thenBy { it.second.copyId })
        ?.second ?: return null
    val albumMates = latest.albumId?.let { id -> tracks.filter { it.albumId == id } }.orEmpty()
    val playlist = input.playlists
        .filter { latest.clusterKey in it.clusterKeys }
        .maxByOrNull { list ->
            tracks.filter { it.clusterKey in list.clusterKeys }.mapNotNull { it.lastPlayedAtMs }.maxOrNull() ?: Long.MIN_VALUE
        }
    val playlistMates = playlist?.let { list -> tracks.filter { it.clusterKey in list.clusterKeys } }.orEmpty()
    val folderMates = latest.folder.takeIf { it.isNotBlank() }?.let { folder ->
        tracks.filter { it.folder == folder }
    }.orEmpty()
    val playedAt = latest.lastPlayedAtMs
    val item = when {
        playlist != null && playlistMates.size > 1 &&
            playlistMates.mapNotNull { it.lastPlayedAtMs }.maxOrNull() == playedAt ->
            resumeList(playlist.name, playlist.name, ordered(playlistMates), latest)
        albumMates.size > 1 -> {
            val album = input.albums.find { it.id == latest.albumId }
            resumeList(
                album?.title ?: latest.albumTitle.orEmpty().ifBlank { latest.title },
                album?.artistName ?: latest.artistName,
                ordered(albumMates),
                latest,
            )
        }
        folderMates.size > 1 -> resumeList(
            folderParentName(latest.folder),
            folderParentLine(latest.folder),
            ordered(folderMates),
            latest,
        )
        else -> resumeList(latest.title, latest.artistName, listOf(latest), latest)
    }
    return HomeShelf(HomeShelfKind.ContinueListening, "continue", listOf(item))
}

private fun ordered(rows: List<HomeTrack>): List<HomeTrack> =
    rows.sortedWith(compareByDescending<HomeTrack> { it.lastPlayedAtMs ?: 0L }.thenBy { it.copyId })

private fun resumeList(
    title: String,
    subtitle: String,
    rows: List<HomeTrack>,
    latest: HomeTrack,
): HomeItem.Resume {
    val ids = rows.map { it.copyId }
    val start = ids.indexOf(latest.copyId).coerceAtLeast(0)
    return HomeItem.Resume(
        key = "continue",
        title = title.ifBlank { latest.title },
        subtitle = subtitle,
        copyIds = ids,
        startIndex = start,
        mediaStoreAlbumId = latest.mediaStoreAlbumId.artwork(),
        mediaStoreId = latest.mediaStoreId.artwork(),
    )
}

private fun folderParentName(path: String): String {
    val normalized = path.trim().replace('\\', '/').trim('/')
    return normalized.substringAfterLast('/').ifBlank { normalized }
}

private fun notHeard(tracks: List<HomeTrack>, now: Long): HomeShelf? {
    val cutoff = now - HOME_MOST_PLAYED_WINDOW_MS
    val rows = tracks.mapNotNull { track ->
        val at = track.lastPlayedAtMs?.takeIf { it <= cutoff } ?: return@mapNotNull null
        at to track
    }.sortedWith(compareBy<Pair<Long, HomeTrack>> { it.first }.thenBy { it.second.copyId })
        .map { it.second }
    return trackShelf(HomeShelfKind.NotHeard, "not-heard", rows)
}

private fun mixShelf(tracks: List<HomeTrack>, window: Map<String, Int>): HomeShelf? {
    data class Rank(
        val key: String,
        val name: String,
        val artistId: String?,
        val windowPlays: Int,
        val total: Int,
        val own: List<HomeTrack>,
    )
    val ranks = tracks
        .filter { it.artistId != null || it.artistName.isNotBlank() }
        .groupBy { track ->
            track.artistId?.let { "id:$it" } ?: "name:${track.artistName.trim().lowercase()}"
        }
        .map { (key, rows) ->
            val unique = rows.distinctBy { it.clusterKey }
            val name = unique.filter { it.artistName.isNotBlank() }.minByOrNull { it.copyId }?.artistName ?: key
            Rank(
                key = key,
                name = name,
                artistId = key.removePrefix("id:").takeIf { key.startsWith("id:") },
                windowPlays = unique.sumOf { window[it.clusterKey] ?: 0 },
                total = unique.sumOf { it.playCount },
                own = unique,
            )
        }
    val useWindow = ranks.any { it.windowPlays > 0 }
    val eligible = ranks.filter { if (useWindow) it.windowPlays > 0 else it.total > 0 }
    val top = eligible.sortedWith(
        if (useWindow) {
            compareByDescending<Rank> { it.windowPlays }.thenByDescending { it.total }.thenBy { it.key }
        } else {
            compareByDescending<Rank> { it.total }.thenBy { it.key }
        },
    ).take(HOME_MIX_LIMIT)
    val items = top.map { rank -> mixItem(rank.key, rank.artistId, rank.name, rank.own, tracks) }
    return if (items.isEmpty()) null else HomeShelf(HomeShelfKind.Mixes, "for-you", items)
}

private fun mixItem(
    key: String,
    artistId: String?,
    name: String,
    own: List<HomeTrack>,
    all: List<HomeTrack>,
): HomeItem.Mix {
    val ownClusters = own.map { it.clusterKey }.toSet()
    val albums = own.mapNotNull { it.albumId }.toSet()
    val genres = own.mapNotNull { it.genre.normalized() }.toSet()
    val similar = all.filter { track ->
        track.clusterKey !in ownClusters && (
            (track.albumId != null && track.albumId in albums) ||
                (genres.isNotEmpty() && track.genre.normalized() in genres)
            )
    }
    val picked = (own + similar)
        .distinctBy { it.clusterKey }
        .sortedWith(
            compareBy<HomeTrack> { if (it.clusterKey in ownClusters) 0 else 1 }
                .thenByDescending { it.playCount }
                .thenBy { it.title.lowercase() }
                .thenBy { it.copyId },
        )
        .take(HOME_MIX_TRACKS)
    val art = own.sortedWith(compareByDescending<HomeTrack> { it.lastPlayedAtMs ?: 0L }.thenBy { it.copyId })
        .firstNotNullOfOrNull { it.mediaStoreAlbumId.artwork() }
        ?: picked.firstNotNullOfOrNull { it.mediaStoreAlbumId.artwork() }
    return HomeItem.Mix(
        key = "mix:$key",
        artistId = artistId,
        artistName = name,
        copyIds = picked.map { it.copyId },
        mediaStoreAlbumId = art,
    )
}

private fun trackShelf(kind: HomeShelfKind, key: String, rows: List<HomeTrack>): HomeShelf? {
    if (rows.isEmpty()) return null
    return HomeShelf(kind, key, rows.take(HOME_SHELF_LIMIT).map { it.toItem() })
}

private fun HomeTrack.toItem(): HomeItem.Track = HomeItem.Track(
    key = "track:$copyId",
    copyId = copyId,
    clusterKey = clusterKey,
    title = title,
    subtitle = artistName,
    mediaStoreAlbumId = mediaStoreAlbumId.artwork(),
    telegram = telegram,
    albumLibraryId = albumId,
    artistLibraryId = artistId,
    mediaStoreId = mediaStoreId,
)

private fun pinnedShelf(pins: List<PinnedFolder>, tracks: List<HomeTrack>): HomeShelf? {
    if (pins.isEmpty() || tracks.isEmpty()) return null
    return HomeShelf(
        kind = HomeShelfKind.PinnedFolders,
        key = "pinned-folders",
        items = pins.map { pin ->
            HomeItem.Folder(
                key = "pin:${pin.key}",
                folderKey = pin.key,
                kind = pin.kind,
                title = pin.displayName.ifBlank { pin.key },
                albumIds = pin.albumIds,
                songCount = pin.songCount,
                parentPath = pin.parentPath.ifBlank { folderParentLine(pin.key) },
            )
        },
    )
}

private fun HomeItem.artworkId(): Long? = when (this) {
    is HomeItem.Track -> mediaStoreAlbumId
    is HomeItem.Album -> mediaStoreAlbumId
    is HomeItem.Playlist -> mediaStoreAlbumId
    is HomeItem.Mix -> mediaStoreAlbumId
    is HomeItem.Folder -> albumIds.firstOrNull { it != 0L }
    is HomeItem.Resume -> mediaStoreAlbumId
}

private fun Long?.artwork(): Long? = this?.takeIf { it != 0L }

private fun String?.normalized(): String? = this?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

internal fun HomeInput.withoutUnknownBuckets(): HomeInput = copy(
    tracks = tracks.map { track ->
        track.copy(
            artistName = if (track.artistName == UNKNOWN_CREDIT_BUCKET) "" else track.artistName,
            albumTitle = track.albumTitle?.takeUnless { it == UNKNOWN_CREDIT_BUCKET },
        )
    },
    albums = albums.map { album ->
        album.copy(
            title = if (album.title == UNKNOWN_CREDIT_BUCKET) "" else album.title,
            artistName = album.artistName?.takeUnless { it == UNKNOWN_CREDIT_BUCKET },
        )
    },
)
