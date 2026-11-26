// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.library.LibraryQuery
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.PlaylistRepository
import io.github.sirtypeofficial.nava.library.SmartPlaylistRow
import io.github.sirtypeofficial.nava.library.SmartPlaylists
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.ArtistId
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.PlaylistId
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import kotlinx.coroutines.flow.first

/**
 * Home shelves on the phone are capped at 12 and prefer a 30-day most-played window.
 * Auto uses [SmartPlaylists] (limit [AUTO_SMART_LIMIT], all-time most played) so the
 * car lists stay useful. Favorites are not capped.
 */
internal class RepositoryBrowseLoader(
    private val library: LibraryRepository,
    private val playlists: PlaylistRepository,
    private val smart: SmartPlaylists,
    private val settings: SettingsRepository,
    private val telegramIndex: TelegramPlaybackIndex,
    private val labelsOf: () -> BrowseLabels,
) : BrowseLoader {
    override fun labels(): BrowseLabels = labelsOf()

    override suspend fun load(node: BrowseNode): BrowseCatalog = when (val target = node.queueTarget()) {
        BrowseNode.Root, BrowseNode.Home -> BrowseCatalog()
        BrowseNode.RecentlyPlayed -> BrowseCatalog(recent = smartSongs(smart.recentlyPlayed(AUTO_SMART_LIMIT)))
        BrowseNode.MostPlayed -> BrowseCatalog(mostPlayed = smartSongs(smart.mostPlayed(AUTO_SMART_LIMIT)))
        BrowseNode.RecentlyAdded -> BrowseCatalog(recentlyAdded = smartSongs(smart.recentlyAdded(AUTO_SMART_LIMIT)))
        BrowseNode.Favorites -> BrowseCatalog(favorites = smartSongs(smart.favorites()))
        BrowseNode.Songs -> BrowseCatalog(songs = rows(hideDuplicates()).map { it.toBrowseSong() })
        BrowseNode.Albums -> BrowseCatalog(albums = albumHeaders())
        is BrowseNode.Album -> albumCatalog(target.id)
        BrowseNode.Artists -> BrowseCatalog(artists = artistHeaders())
        is BrowseNode.Artist -> artistCatalog(target.id)
        BrowseNode.Playlists -> BrowseCatalog(playlists = playlistHeaders())
        is BrowseNode.Playlist -> playlistCatalog(target.id)
        is BrowseNode.Search -> {
            val hits = search(target.query, AUTO_SEARCH_LIMIT)
            BrowseCatalog(searchSongs = hits.songs, albums = hits.albums, artists = hits.artists)
        }
        is BrowseNode.Song -> BrowseCatalog()
    }

    override suspend fun search(query: String, limit: Int): SearchHits {
        if (query.isBlank() || limit <= 0) return SearchHits()
        val result = library.search(query, hideDuplicates())
        return SearchHits(
            songs = result.songs.take(limit).map { it.toBrowseSong() },
            albums = result.albums.take(limit).map { it.toHeader() },
            artists = result.artists.take(limit).map { it.toHeader() },
        )
    }

    override suspend fun urisFor(copyIds: List<String>): Map<String, String> {
        if (copyIds.isEmpty()) return emptyMap()
        val telegram = library.telegramFileIds()
        val links = library.telegramLocalLinks()
        telegramIndex.rememberAll(telegram)
        telegramIndex.rememberLinks(links)
        return copyIds.distinct().mapNotNull { id ->
            val uri = playbackUri(CopyId(id), telegram[id], links[id]) ?: return@mapNotNull null
            id to uri
        }.toMap()
    }

    private suspend fun hideDuplicates(): Boolean = settings.hideDuplicates.first()

    private suspend fun rows(hide: Boolean): List<LibraryRow> =
        library.songs(LibraryQuery(hideDuplicates = hide), null, Int.MAX_VALUE).items

    private suspend fun smartSongs(rows: List<SmartPlaylistRow>): List<BrowseSong> {
        if (rows.isEmpty()) return emptyList()
        val known = library.songs(LibraryQuery(hideDuplicates = false), null, Int.MAX_VALUE)
            .items
            .associateBy { it.copy.id.value }
        return rows.map { row ->
            val knownSong = known[row.copyId]?.toBrowseSong()
            if (knownSong == null) {
                BrowseSong(
                    copyId = row.copyId,
                    title = row.title,
                    artist = null,
                    artworkUri = null,
                )
            } else {
                knownSong.copy(title = row.title.ifBlank { knownSong.title })
            }
        }
    }

    private suspend fun albumHeaders(): List<BrowseAlbum> =
        library.albums(LibraryQuery(), null, Int.MAX_VALUE).items.map { it.toHeader() }

    private suspend fun artistHeaders(): List<BrowseArtist> =
        library.artists(LibraryQuery(), null, Int.MAX_VALUE).items.map { artist ->
            BrowseArtist(id = artist.id.value, name = artist.name.ifBlank { artist.id.value })
        }

    private suspend fun albumCatalog(id: String): BrowseCatalog {
        val details = library.album(AlbumId(id)) ?: return BrowseCatalog()
        val hide = hideDuplicates()
        return BrowseCatalog(
            albums = listOf(
                details.album.toHeader().copy(songs = details.tracks.visible(hide).map { it.toBrowseSong() }),
            ),
        )
    }

    private suspend fun artistCatalog(id: String): BrowseCatalog {
        val details = library.artist(ArtistId(id)) ?: return BrowseCatalog()
        val hide = hideDuplicates()
        return BrowseCatalog(
            artists = listOf(
                BrowseArtist(
                    id = details.artist.id.value,
                    name = details.artist.name.ifBlank { details.artist.id.value },
                    songs = details.tracks.visible(hide).map { it.toBrowseSong() },
                ),
            ),
        )
    }

    private suspend fun playlistHeaders(): List<BrowsePlaylist> =
        playlists.observeAll().first().map { list ->
            BrowsePlaylist(id = list.id.value, title = list.name.ifBlank { list.id.value })
        }

    private suspend fun playlistCatalog(id: String): BrowseCatalog {
        val detail = playlists.observe(PlaylistId(id)).first() ?: return BrowseCatalog()
        val hide = hideDuplicates()
        val hiddenIds = library.hiddenCopyIds()
        val known = rows(hide = false).associateBy { it.copy.id.value }
        val songs = detail.entries.sortedBy { it.position }.mapNotNull { entry ->
            if (entry.copyId.value in hiddenIds) return@mapNotNull null
            val row = known[entry.copyId.value]
            if (row != null && hide && !row.isPreferred) return@mapNotNull null
            row?.toBrowseSong() ?: BrowseSong(
                copyId = entry.copyId.value,
                title = entry.title?.takeIf { it.isNotBlank() }.orEmpty(),
                artist = null,
                artworkUri = null,
            )
        }
        return BrowseCatalog(
            playlists = listOf(
                BrowsePlaylist(
                    id = detail.id.value,
                    title = detail.name.ifBlank { detail.id.value },
                    songs = songs,
                ),
            ),
        )
    }
}

private fun List<LibraryRow>.visible(hide: Boolean): List<LibraryRow> =
    if (hide) filter { it.isPreferred } else this

private fun LibraryRow.toBrowseSong(): BrowseSong {
    val artist = copy.artists.filter { it.isNotBlank() }.joinToString().ifBlank { null }
    return BrowseSong(
        copyId = copy.id.value,
        title = copy.title,
        artist = artist,
        artworkUri = albumArtKey(mediaStoreAlbumId),
        album = copy.album?.takeIf { it.isNotBlank() },
        albumArtist = artist?.takeIf { !copy.album.isNullOrBlank() },
        durationMs = copy.durationMs,
    )
}

private fun Album.toHeader(): BrowseAlbum = BrowseAlbum(
    id = id.value,
    title = title.ifBlank { id.value },
    artist = artistName,
    artworkUri = albumArtKey(mediaStoreAlbumId),
)

private fun Artist.toHeader(): BrowseArtist = BrowseArtist(
    id = id.value,
    name = name.ifBlank { id.value },
)
