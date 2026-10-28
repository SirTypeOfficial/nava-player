// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

internal sealed interface BrowseNode {
    data object Root : BrowseNode
    data object Home : BrowseNode
    data object RecentlyPlayed : BrowseNode
    data object MostPlayed : BrowseNode
    data object RecentlyAdded : BrowseNode
    data object Playlists : BrowseNode
    data class Playlist(val id: String) : BrowseNode
    data object Albums : BrowseNode
    data class Album(val id: String) : BrowseNode
    data object Artists : BrowseNode
    data class Artist(val id: String) : BrowseNode
    data object Songs : BrowseNode
    data object Favorites : BrowseNode
    data class Search(val query: String) : BrowseNode
    data class Song(val copyId: String, val queue: QueueParent) : BrowseNode
}

internal sealed interface QueueParent {
    data object Songs : QueueParent
    data object Favorites : QueueParent
    data object RecentlyPlayed : QueueParent
    data object MostPlayed : QueueParent
    data object RecentlyAdded : QueueParent
    data class Album(val id: String) : QueueParent
    data class Playlist(val id: String) : QueueParent
    data class Artist(val id: String) : QueueParent
    data class Search(val query: String) : QueueParent
}

internal object BrowseMediaIds {
    fun encode(node: BrowseNode): String = when (node) {
        BrowseNode.Root -> ROOT
        BrowseNode.Home -> HOME
        BrowseNode.RecentlyPlayed -> RECENT
        BrowseNode.MostPlayed -> MOST
        BrowseNode.RecentlyAdded -> ADDED
        BrowseNode.Playlists -> PLAYLISTS
        is BrowseNode.Playlist -> "$PLAYLIST_PREFIX${enc(node.id)}"
        BrowseNode.Albums -> ALBUMS
        is BrowseNode.Album -> "$ALBUM_PREFIX${enc(node.id)}"
        BrowseNode.Artists -> ARTISTS
        is BrowseNode.Artist -> "$ARTIST_PREFIX${enc(node.id)}"
        BrowseNode.Songs -> SONGS
        BrowseNode.Favorites -> FAVORITES
        is BrowseNode.Search -> "$SEARCH_PREFIX${enc(node.query)}"
        is BrowseNode.Song -> encodeSong(node)
    }

    fun decode(raw: String): BrowseNode? = when (raw) {
        ROOT -> BrowseNode.Root
        HOME -> BrowseNode.Home
        RECENT -> BrowseNode.RecentlyPlayed
        MOST -> BrowseNode.MostPlayed
        ADDED -> BrowseNode.RecentlyAdded
        PLAYLISTS -> BrowseNode.Playlists
        ALBUMS -> BrowseNode.Albums
        ARTISTS -> BrowseNode.Artists
        SONGS -> BrowseNode.Songs
        FAVORITES -> BrowseNode.Favorites
        else -> when {
            raw.startsWith(PLAYLIST_PREFIX) -> id(raw.removePrefix(PLAYLIST_PREFIX))?.let(BrowseNode::Playlist)
            raw.startsWith(ALBUM_PREFIX) -> id(raw.removePrefix(ALBUM_PREFIX))?.let(BrowseNode::Album)
            raw.startsWith(ARTIST_PREFIX) -> id(raw.removePrefix(ARTIST_PREFIX))?.let(BrowseNode::Artist)
            raw.startsWith(SEARCH_PREFIX) -> id(raw.removePrefix(SEARCH_PREFIX))?.let(BrowseNode::Search)
            raw.startsWith(SONG_PREFIX) -> decodeSong(raw.removePrefix(SONG_PREFIX))
            else -> null
        }
    }

    private fun encodeSong(node: BrowseNode.Song): String {
        val copy = enc(node.copyId)
        if (node.queue == QueueParent.Songs) return "$SONG_PREFIX$copy"
        return "$SONG_PREFIX$copy:${encodeParent(node.queue)}"
    }

    private fun decodeSong(rest: String): BrowseNode? {
        if (rest.isEmpty()) return null
        val split = rest.indexOf(':')
        val copy = id(if (split < 0) rest else rest.substring(0, split)) ?: return null
        if (split < 0) return BrowseNode.Song(copy, QueueParent.Songs)
        val parent = decodeParent(rest.substring(split + 1)) ?: return null
        return BrowseNode.Song(copy, parent)
    }

    private fun encodeParent(parent: QueueParent): String = when (parent) {
        QueueParent.Songs -> SONGS
        QueueParent.Favorites -> FAVORITES
        QueueParent.RecentlyPlayed -> RECENT
        QueueParent.MostPlayed -> MOST
        QueueParent.RecentlyAdded -> ADDED
        is QueueParent.Album -> "$ALBUM_PREFIX${enc(parent.id)}"
        is QueueParent.Playlist -> "$PLAYLIST_PREFIX${enc(parent.id)}"
        is QueueParent.Artist -> "$ARTIST_PREFIX${enc(parent.id)}"
        is QueueParent.Search -> "$SEARCH_PREFIX${enc(parent.query)}"
    }

    private fun decodeParent(raw: String): QueueParent? = when (raw) {
        SONGS -> QueueParent.Songs
        FAVORITES -> QueueParent.Favorites
        RECENT -> QueueParent.RecentlyPlayed
        MOST -> QueueParent.MostPlayed
        ADDED -> QueueParent.RecentlyAdded
        else -> when {
            raw.startsWith(ALBUM_PREFIX) -> id(raw.removePrefix(ALBUM_PREFIX))?.let(QueueParent::Album)
            raw.startsWith(PLAYLIST_PREFIX) -> id(raw.removePrefix(PLAYLIST_PREFIX))?.let(QueueParent::Playlist)
            raw.startsWith(ARTIST_PREFIX) -> id(raw.removePrefix(ARTIST_PREFIX))?.let(QueueParent::Artist)
            raw.startsWith(SEARCH_PREFIX) -> id(raw.removePrefix(SEARCH_PREFIX))?.let(QueueParent::Search)
            else -> null
        }
    }

    private fun id(raw: String): String? = dec(raw)?.takeIf { it.isNotEmpty() }

    private fun enc(value: String): String = buildString(value.length) {
        value.forEach { ch ->
            if (ch == '%' || ch == ':') {
                append('%')
                append(HEX[ch.code ushr 4])
                append(HEX[ch.code and 0xF])
            } else {
                append(ch)
            }
        }
    }

    private fun dec(value: String): String? {
        val out = StringBuilder(value.length)
        var index = 0
        while (index < value.length) {
            val ch = value[index]
            if (ch != '%') {
                out.append(ch)
                index += 1
                continue
            }
            if (index + 2 >= value.length) return null
            val hi = hex(value[index + 1]) ?: return null
            val lo = hex(value[index + 2]) ?: return null
            out.append((hi shl 4 or lo).toChar())
            index += 3
        }
        return out.toString()
    }

    private fun hex(ch: Char): Int? = when (ch) {
        in '0'..'9' -> ch - '0'
        in 'a'..'f' -> ch - 'a' + 10
        in 'A'..'F' -> ch - 'A' + 10
        else -> null
    }

    private const val HEX = "0123456789ABCDEF"
    private const val ROOT = "root"
    private const val HOME = "home"
    private const val RECENT = "home:recent"
    private const val MOST = "home:most"
    private const val ADDED = "home:added"
    private const val PLAYLISTS = "playlists"
    private const val PLAYLIST_PREFIX = "playlist:"
    private const val ALBUMS = "albums"
    private const val ALBUM_PREFIX = "album:"
    private const val ARTISTS = "artists"
    private const val ARTIST_PREFIX = "artist:"
    private const val SONGS = "songs"
    private const val SONG_PREFIX = "song:"
    private const val FAVORITES = "favorites"
    private const val SEARCH_PREFIX = "search:"
}

internal fun BrowseNode.queueTarget(): BrowseNode = when (this) {
    is BrowseNode.Song -> when (val queue = queue) {
        QueueParent.Songs -> BrowseNode.Songs
        QueueParent.Favorites -> BrowseNode.Favorites
        QueueParent.RecentlyPlayed -> BrowseNode.RecentlyPlayed
        QueueParent.MostPlayed -> BrowseNode.MostPlayed
        QueueParent.RecentlyAdded -> BrowseNode.RecentlyAdded
        is QueueParent.Album -> BrowseNode.Album(queue.id)
        is QueueParent.Playlist -> BrowseNode.Playlist(queue.id)
        is QueueParent.Artist -> BrowseNode.Artist(queue.id)
        is QueueParent.Search -> BrowseNode.Search(queue.query)
    }
    else -> this
}
