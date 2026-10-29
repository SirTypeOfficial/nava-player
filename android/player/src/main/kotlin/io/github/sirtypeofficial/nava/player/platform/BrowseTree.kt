// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

internal const val AUTO_SEARCH_LIMIT = 20
internal const val AUTO_SMART_LIMIT = 100

internal enum class BrowseChildStyle { List, Grid, CategoryList }

internal enum class BrowseMediaType {
    Root,
    Home,
    AlbumsFolder,
    ArtistsFolder,
    PlaylistsFolder,
    SongsFolder,
    Favorites,
    Shelf,
    Album,
    Artist,
    Playlist,
    Song,
}

internal data class BrowseSong(
    val copyId: String,
    val title: String,
    val artist: String?,
    val artworkUri: String?,
    val album: String? = null,
    val albumArtist: String? = null,
    val durationMs: Long = 0L,
)

internal data class BrowseAlbum(
    val id: String,
    val title: String,
    val artist: String?,
    val artworkUri: String?,
    val songs: List<BrowseSong> = emptyList(),
)

internal data class BrowseArtist(
    val id: String,
    val name: String,
    val songs: List<BrowseSong> = emptyList(),
)

internal data class BrowsePlaylist(
    val id: String,
    val title: String,
    val songs: List<BrowseSong> = emptyList(),
)

internal data class BrowseCatalog(
    val songs: List<BrowseSong> = emptyList(),
    val albums: List<BrowseAlbum> = emptyList(),
    val artists: List<BrowseArtist> = emptyList(),
    val playlists: List<BrowsePlaylist> = emptyList(),
    val recent: List<BrowseSong> = emptyList(),
    val mostPlayed: List<BrowseSong> = emptyList(),
    val recentlyAdded: List<BrowseSong> = emptyList(),
    val favorites: List<BrowseSong> = emptyList(),
    val searchSongs: List<BrowseSong> = emptyList(),
)

internal data class SearchHits(
    val songs: List<BrowseSong> = emptyList(),
    val albums: List<BrowseAlbum> = emptyList(),
    val artists: List<BrowseArtist> = emptyList(),
)

internal data class BrowseEntry(
    val id: String,
    val title: String,
    val subtitle: String?,
    val browsable: Boolean,
    val playable: Boolean,
    val childStyle: BrowseChildStyle?,
    val artworkUri: String?,
    val mediaType: BrowseMediaType,
    val album: String? = null,
    val albumArtist: String? = null,
    val durationMs: Long = 0L,
)

internal data class PlayPlan(val songs: List<BrowseSong>, val startIndex: Int)

internal data class BrowseLabels(
    val root: String,
    val home: String,
    val recent: String,
    val mostPlayed: String,
    val recentlyAdded: String,
    val playlists: String,
    val albums: String,
    val artists: String,
    val songs: String,
    val favorites: String,
) {
    companion object {
        val English = BrowseLabels(
            root = "Nava",
            home = "Home",
            recent = "Recently played",
            mostPlayed = "Most played",
            recentlyAdded = "Recently added",
            playlists = "Playlists",
            albums = "Albums",
            artists = "Artists",
            songs = "Songs",
            favorites = "Favorites",
        )
    }
}

internal fun browseChildStyle(node: BrowseNode): BrowseChildStyle? = when (node) {
    BrowseNode.Root -> BrowseChildStyle.CategoryList
    BrowseNode.Albums, BrowseNode.Artists -> BrowseChildStyle.Grid
    is BrowseNode.Song -> null
    else -> BrowseChildStyle.List
}

internal fun <T> pageSlice(items: List<T>, page: Int, pageSize: Int): List<T> {
    if (items.isEmpty() || page < 0 || pageSize <= 0) return emptyList()
    if (pageSize == Int.MAX_VALUE) return if (page == 0) items else emptyList()
    val start = page.toLong() * pageSize.toLong()
    if (start >= items.size) return emptyList()
    val from = start.toInt()
    val to = minOf(items.size.toLong(), start + pageSize.toLong()).toInt()
    return items.subList(from, to).toList()
}

internal fun browseChildren(node: BrowseNode, catalog: BrowseCatalog, labels: BrowseLabels): List<BrowseEntry> =
    when (node) {
        BrowseNode.Root -> ROOT_CHILDREN.map { child -> browseEntry(child, catalog, labels)!! }
        BrowseNode.Home -> HOME_CHILDREN.map { child -> browseEntry(child, catalog, labels)!! }
        BrowseNode.Playlists -> catalog.playlists.map(::playlistEntry)
        is BrowseNode.Playlist -> songsOf(catalog.playlists.find { it.id == node.id }?.songs, QueueParent.Playlist(node.id))
        BrowseNode.Albums -> catalog.albums.map(::albumEntry)
        is BrowseNode.Album -> songsOf(catalog.albums.find { it.id == node.id }?.songs, QueueParent.Album(node.id))
        BrowseNode.Artists -> catalog.artists.map(::artistEntry)
        is BrowseNode.Artist -> songsOf(catalog.artists.find { it.id == node.id }?.songs, QueueParent.Artist(node.id))
        BrowseNode.Songs -> songsOf(catalog.songs, QueueParent.Songs)
        BrowseNode.Favorites -> songsOf(catalog.favorites, QueueParent.Favorites)
        BrowseNode.RecentlyPlayed -> songsOf(catalog.recent, QueueParent.RecentlyPlayed)
        BrowseNode.MostPlayed -> songsOf(catalog.mostPlayed, QueueParent.MostPlayed)
        BrowseNode.RecentlyAdded -> songsOf(catalog.recentlyAdded, QueueParent.RecentlyAdded)
        is BrowseNode.Search -> searchEntries(
            SearchHits(catalog.searchSongs, catalog.albums, catalog.artists),
            node.query,
            Int.MAX_VALUE,
        )
        is BrowseNode.Song -> emptyList()
    }

internal fun browseEntry(node: BrowseNode, catalog: BrowseCatalog, labels: BrowseLabels): BrowseEntry? = when (node) {
    BrowseNode.Root -> folder(node, labels.root, BrowseMediaType.Root, playable = false)
    BrowseNode.Home -> folder(node, labels.home, BrowseMediaType.Home, playable = false)
    BrowseNode.RecentlyPlayed -> folder(node, labels.recent, BrowseMediaType.Shelf, playable = true)
    BrowseNode.MostPlayed -> folder(node, labels.mostPlayed, BrowseMediaType.Shelf, playable = true)
    BrowseNode.RecentlyAdded -> folder(node, labels.recentlyAdded, BrowseMediaType.Shelf, playable = true)
    BrowseNode.Playlists -> folder(node, labels.playlists, BrowseMediaType.PlaylistsFolder, playable = false)
    BrowseNode.Albums -> folder(node, labels.albums, BrowseMediaType.AlbumsFolder, playable = false)
    BrowseNode.Artists -> folder(node, labels.artists, BrowseMediaType.ArtistsFolder, playable = false)
    BrowseNode.Songs -> folder(node, labels.songs, BrowseMediaType.SongsFolder, playable = true)
    BrowseNode.Favorites -> folder(node, labels.favorites, BrowseMediaType.Favorites, playable = true)
    is BrowseNode.Playlist -> catalog.playlists.find { it.id == node.id }?.let(::playlistEntry)
    is BrowseNode.Album -> catalog.albums.find { it.id == node.id }?.let(::albumEntry)
    is BrowseNode.Artist -> catalog.artists.find { it.id == node.id }?.let(::artistEntry)
    is BrowseNode.Search -> folder(node, node.query, BrowseMediaType.Shelf, playable = false)
    is BrowseNode.Song -> songEntry(knownSong(catalog, node) ?: BrowseSong(node.copyId, node.copyId, null, null), node.queue)
}

internal fun searchEntries(hits: SearchHits, query: String, limit: Int): List<BrowseEntry> {
    if (limit <= 0) return emptyList()
    val out = ArrayList<BrowseEntry>(minOf(limit, hits.songs.size + hits.albums.size + hits.artists.size))
    for (song in hits.songs) {
        if (out.size >= limit) return out
        out += songEntry(song, QueueParent.Search(query))
    }
    for (album in hits.albums) {
        if (out.size >= limit) return out
        out += albumEntry(album)
    }
    for (artist in hits.artists) {
        if (out.size >= limit) return out
        out += artistEntry(artist)
    }
    return out
}

internal fun browsePlayPlan(node: BrowseNode, catalog: BrowseCatalog): PlayPlan? = when (node) {
    is BrowseNode.Song -> songPlan(node, catalog)
    BrowseNode.Songs -> atStart(catalog.songs)
    BrowseNode.Favorites -> atStart(catalog.favorites)
    BrowseNode.RecentlyPlayed -> atStart(catalog.recent)
    BrowseNode.MostPlayed -> atStart(catalog.mostPlayed)
    BrowseNode.RecentlyAdded -> atStart(catalog.recentlyAdded)
    is BrowseNode.Album -> atStart(catalog.albums.find { it.id == node.id }?.songs.orEmpty())
    is BrowseNode.Playlist -> atStart(catalog.playlists.find { it.id == node.id }?.songs.orEmpty())
    is BrowseNode.Artist -> atStart(catalog.artists.find { it.id == node.id }?.songs.orEmpty())
    is BrowseNode.Search -> atStart(catalog.searchSongs)
    else -> null
}

private val ROOT_CHILDREN = listOf(
    BrowseNode.Home,
    BrowseNode.Playlists,
    BrowseNode.Albums,
    BrowseNode.Artists,
    BrowseNode.Songs,
    BrowseNode.Favorites,
)

private val HOME_CHILDREN = listOf(
    BrowseNode.RecentlyPlayed,
    BrowseNode.MostPlayed,
    BrowseNode.RecentlyAdded,
)

private fun folder(node: BrowseNode, title: String, type: BrowseMediaType, playable: Boolean): BrowseEntry =
    BrowseEntry(
        id = BrowseMediaIds.encode(node),
        title = title.ifBlank { BrowseMediaIds.encode(node) },
        subtitle = null,
        browsable = true,
        playable = playable,
        childStyle = browseChildStyle(node),
        artworkUri = null,
        mediaType = type,
    )

private fun albumEntry(album: BrowseAlbum): BrowseEntry = BrowseEntry(
    id = BrowseMediaIds.encode(BrowseNode.Album(album.id)),
    title = album.title.ifBlank { album.id },
    subtitle = album.artist,
    browsable = true,
    playable = true,
    childStyle = BrowseChildStyle.List,
    artworkUri = album.artworkUri,
    mediaType = BrowseMediaType.Album,
)

private fun artistEntry(artist: BrowseArtist): BrowseEntry = BrowseEntry(
    id = BrowseMediaIds.encode(BrowseNode.Artist(artist.id)),
    title = artist.name.ifBlank { artist.id },
    subtitle = null,
    browsable = true,
    playable = true,
    childStyle = BrowseChildStyle.List,
    artworkUri = artist.songs.firstNotNullOfOrNull { it.artworkUri },
    mediaType = BrowseMediaType.Artist,
)

private fun playlistEntry(playlist: BrowsePlaylist): BrowseEntry = BrowseEntry(
    id = BrowseMediaIds.encode(BrowseNode.Playlist(playlist.id)),
    title = playlist.title.ifBlank { playlist.id },
    subtitle = null,
    browsable = true,
    playable = true,
    childStyle = BrowseChildStyle.List,
    artworkUri = playlist.songs.firstNotNullOfOrNull { it.artworkUri },
    mediaType = BrowseMediaType.Playlist,
)

private fun songEntry(song: BrowseSong, queue: QueueParent): BrowseEntry = BrowseEntry(
    id = BrowseMediaIds.encode(BrowseNode.Song(song.copyId, queue)),
    title = song.title.takeIf { it.isNotBlank() && it != song.copyId }.orEmpty(),
    subtitle = song.artist,
    browsable = false,
    playable = true,
    childStyle = null,
    artworkUri = song.artworkUri,
    mediaType = BrowseMediaType.Song,
    album = song.album,
    albumArtist = song.albumArtist,
    durationMs = song.durationMs,
)

private fun songsOf(songs: List<BrowseSong>?, queue: QueueParent): List<BrowseEntry> =
    songs.orEmpty().map { songEntry(it, queue) }

private fun atStart(songs: List<BrowseSong>): PlayPlan? = if (songs.isEmpty()) null else PlayPlan(songs, 0)

private fun songPlan(node: BrowseNode.Song, catalog: BrowseCatalog): PlayPlan {
    val queue = songsFor(node.queue, catalog)
    val index = queue.indexOfFirst { it.copyId == node.copyId }
    if (index >= 0) return PlayPlan(queue, index)
    return PlayPlan(listOf(knownSong(catalog, node) ?: BrowseSong(node.copyId, node.copyId, null, null)), 0)
}

private fun songsFor(parent: QueueParent, catalog: BrowseCatalog): List<BrowseSong> = when (parent) {
    QueueParent.Songs -> catalog.songs
    QueueParent.Favorites -> catalog.favorites
    QueueParent.RecentlyPlayed -> catalog.recent
    QueueParent.MostPlayed -> catalog.mostPlayed
    QueueParent.RecentlyAdded -> catalog.recentlyAdded
    is QueueParent.Album -> catalog.albums.find { it.id == parent.id }?.songs.orEmpty()
    is QueueParent.Playlist -> catalog.playlists.find { it.id == parent.id }?.songs.orEmpty()
    is QueueParent.Artist -> catalog.artists.find { it.id == parent.id }?.songs.orEmpty()
    is QueueParent.Search -> catalog.searchSongs
}

private fun knownSong(catalog: BrowseCatalog, node: BrowseNode.Song): BrowseSong? {
    songsFor(node.queue, catalog).find { it.copyId == node.copyId }?.let { return it }
    return sequenceOf(
        catalog.songs.asSequence(),
        catalog.recent.asSequence(),
        catalog.mostPlayed.asSequence(),
        catalog.recentlyAdded.asSequence(),
        catalog.favorites.asSequence(),
        catalog.searchSongs.asSequence(),
        catalog.albums.asSequence().flatMap { it.songs.asSequence() },
        catalog.playlists.asSequence().flatMap { it.songs.asSequence() },
        catalog.artists.asSequence().flatMap { it.songs.asSequence() },
    ).flatten().find { it.copyId == node.copyId }
}
