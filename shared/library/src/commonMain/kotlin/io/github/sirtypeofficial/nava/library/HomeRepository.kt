// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.FavoriteEntity
import io.github.sirtypeofficial.nava.database.LibraryDao
import io.github.sirtypeofficial.nava.database.PlayStatsEntity
import io.github.sirtypeofficial.nava.database.PlaylistDao
import io.github.sirtypeofficial.nava.database.StoredCopyRow
import kotlinx.coroutines.flow.first

interface HomeRepository {
    suspend fun load(zoneOffsetMinutes: Int, hideDuplicates: Boolean = false): HomeModel
}

class HomeRepositoryImpl(
    private val library: LibraryDao,
    private val playlists: PlaylistDao,
    private val clock: () -> Long,
) : HomeRepository {
    override suspend fun load(zoneOffsetMinutes: Int, hideDuplicates: Boolean): HomeModel {
        val now = clock()
        val hour = localHour(now, zoneOffsetMinutes)
        return buildHome(read(now, hideDuplicates), hour)
    }

    private suspend fun read(now: Long, hideDuplicates: Boolean): HomeInput {
        val artistOf = library.copyArtistLinks()
            .groupBy { it.copyId }
            .mapValues { (_, rows) -> rows.minBy { it.position }.artistId }
        val stats = playlists.allStats().associateBy { it.clusterKey }
        val favorites = playlists.allFavorites().associateBy { it.clusterKey }
        val albumRows = library.observeAlbumRows().first().map { row ->
            HomeAlbum(
                id = row.id,
                title = row.title,
                artistName = row.artistName,
                mediaStoreAlbumId = row.mediaStoreAlbumId,
            )
        }
        val membership = playlists.playlistClusters().groupBy({ it.playlistId }, { it.clusterKey })
        val lists = playlists.observePlaylists().first().map { row ->
            HomePlaylistInput(
                id = row.id,
                name = row.name,
                updatedAtMs = row.updatedAtMs,
                clusterKeys = membership[row.id].orEmpty().toSet(),
            )
        }
        val tracks = library.observeCopies().first()
            .filter { row ->
                !hideDuplicates || row.preferredCopyId == null || row.preferredCopyId == row.id
            }
            .map { row -> row.toHomeTrack(artistOf, stats, favorites) }
        val plays = playlists.history().map { HomePlay(it.clusterKey, it.playedAtMs) }
        return HomeInput(
            tracks = tracks,
            albums = albumRows,
            playlists = lists,
            plays = plays,
            nowMs = now,
        )
    }
}

private fun StoredCopyRow.toHomeTrack(
    artistOf: Map<String, String>,
    stats: Map<String, PlayStatsEntity>,
    favorites: Map<String, FavoriteEntity>,
): HomeTrack {
    val cluster = clusterId ?: id
    val stat = stats[cluster]
    val favorite = favorites[cluster]
    return HomeTrack(
        copyId = id,
        clusterKey = cluster,
        title = title,
        artistName = artistDisplay,
        artistId = artistOf[id],
        albumId = albumId,
        albumTitle = albumDisplay,
        genre = null,
        addedAtMs = addedAtMs,
        playCount = stat?.playCount ?: 0,
        lastPlayedAtMs = stat?.lastPlayedAtMs,
        favoritedAtMs = favorite?.favoritedAtMs,
        mediaStoreAlbumId = mediaStoreAlbumId,
        telegram = sourceKind == "telegram" || sourceKind == "telegram_downloaded",
    )
}
