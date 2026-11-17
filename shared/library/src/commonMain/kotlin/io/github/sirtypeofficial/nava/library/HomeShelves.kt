// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

internal const val HOME_JUMP_BACK_LIMIT = 6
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

object HomeSmartRoutes {
    const val FAVORITES = "favorites"
    const val RECENTLY_PLAYED = "recently_played"
    const val MOST_PLAYED = "most_played"
    const val RECENTLY_ADDED = "recently_added"
    const val NEVER_PLAYED = "never_played"
}

enum class HomeShelfKind {
    PinnedFolders,
    JumpBackIn,
    RecentlyPlayed,
    MostPlayed,
    RecentlyAdded,
    Favorites,
    Playlists,
    Mixes,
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
    val preferred: Boolean = true,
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

fun buildHome(input: HomeInput, hour: Int): HomeModel {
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
    val hearts = favorites(tracks, now)
    val never = tracks.filter { it.playCount == 0 }
    val shelves = listOfNotNull(
        pinnedShelf(input.pinned),
        jumpBack(tracks, input, now),
        trackShelf(HomeShelfKind.RecentlyPlayed, "recently-played", recent),
        trackShelf(HomeShelfKind.MostPlayed, "most-played", most),
        trackShelf(HomeShelfKind.RecentlyAdded, "recently-added", added),
        trackShelf(HomeShelfKind.Favorites, "favorites", hearts),
        playlistShelf(tracks, input.playlists, recent, most, added, hearts, never),
        mixShelf(tracks, window),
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

private fun favorites(tracks: List<HomeTrack>, now: Long): List<HomeTrack> =
    tracks.mapNotNull { track ->
        val at = track.favoritedAtMs?.takeIf { it <= now } ?: return@mapNotNull null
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

private data class Jump(val at: Long, val key: String, val item: HomeItem)

private fun jumpBack(tracks: List<HomeTrack>, input: HomeInput, now: Long): HomeShelf? {
    val albums = input.albums.associateBy { it.id }
    val albumJumps = tracks
        .filter { it.albumId != null }
        .mapNotNull { track ->
            val at = track.lastPlayedAtMs?.takeIf { it <= now } ?: return@mapNotNull null
            track.albumId!! to (at to track)
        }
        .groupBy({ it.first }, { it.second })
        .map { (id, rows) ->
            val last = rows.maxOf { it.first }
            val sample = rows.maxBy { it.first }.second
            val album = albums[id]
            Jump(
                at = last,
                key = "album:$id",
                item = HomeItem.Album(
                    key = "album:$id",
                    albumId = id,
                    title = album?.title ?: sample.albumTitle.orEmpty(),
                    subtitle = album?.artistName ?: sample.artistName,
                    mediaStoreAlbumId = (album?.mediaStoreAlbumId ?: sample.mediaStoreAlbumId).artwork(),
                ),
            )
        }
    val playlistJumps = input.playlists.mapNotNull { list ->
        val last = tracks
            .filter { it.clusterKey in list.clusterKeys }
            .mapNotNull { it.lastPlayedAtMs?.takeIf { at -> at <= now } }
            .maxOrNull() ?: return@mapNotNull null
        val art = tracks
            .filter { it.clusterKey in list.clusterKeys }
            .mapNotNull { it.mediaStoreAlbumId.artwork() }
            .firstOrNull()
        Jump(
            at = last,
            key = "user:${list.id}",
            item = HomeItem.Playlist(
                key = "user:${list.id}",
                playlistId = list.id,
                smartRoute = null,
                title = list.name,
                mediaStoreAlbumId = art,
            ),
        )
    }
    val items = (albumJumps + playlistJumps)
        .sortedWith(compareByDescending<Jump> { it.at }.thenBy { it.key })
        .take(HOME_JUMP_BACK_LIMIT)
        .map { it.item }
    return if (items.isEmpty()) null else HomeShelf(HomeShelfKind.JumpBackIn, "jump-back", items)
}

private fun playlistShelf(
    tracks: List<HomeTrack>,
    playlists: List<HomePlaylistInput>,
    recent: List<HomeTrack>,
    most: List<HomeTrack>,
    added: List<HomeTrack>,
    hearts: List<HomeTrack>,
    never: List<HomeTrack>,
): HomeShelf? {
    val smart = listOf(
        HomeSmartRoutes.FAVORITES to hearts,
        HomeSmartRoutes.RECENTLY_PLAYED to recent,
        HomeSmartRoutes.MOST_PLAYED to most,
        HomeSmartRoutes.RECENTLY_ADDED to added,
        HomeSmartRoutes.NEVER_PLAYED to never,
    ).mapNotNull { (route, rows) ->
        if (rows.isEmpty()) null else HomeItem.Playlist(
            key = "smart:$route",
            playlistId = null,
            smartRoute = route,
            title = "",
            mediaStoreAlbumId = rows.firstNotNullOfOrNull { it.mediaStoreAlbumId.artwork() },
        )
    }
    val user = playlists
        .sortedWith(compareByDescending<HomePlaylistInput> { it.updatedAtMs }.thenBy { it.id })
        .map { list ->
            val members = tracks.filter { it.clusterKey in list.clusterKeys }
            HomeItem.Playlist(
                key = "user:${list.id}",
                playlistId = list.id,
                smartRoute = null,
                title = list.name,
                mediaStoreAlbumId = members.firstNotNullOfOrNull { it.mediaStoreAlbumId.artwork() },
            )
        }
    val items = smart + user
    return if (items.isEmpty()) null else HomeShelf(HomeShelfKind.Playlists, "playlists", items)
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
)

private fun pinnedShelf(pins: List<PinnedFolder>): HomeShelf? {
    if (pins.isEmpty()) return null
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
}

private fun Long?.artwork(): Long? = this?.takeIf { it != 0L }

private fun String?.normalized(): String? = this?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
