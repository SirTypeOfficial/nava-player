// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.FavoriteEntity
import io.github.sirtypeofficial.nava.database.LibraryDao
import io.github.sirtypeofficial.nava.database.PinnedFolderDao
import io.github.sirtypeofficial.nava.database.PlayStatsEntity
import io.github.sirtypeofficial.nava.database.PlaylistDao
import io.github.sirtypeofficial.nava.database.StoredCopyRow
import io.github.sirtypeofficial.nava.model.DisplayMetadataNormalizer
import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET
import kotlinx.coroutines.flow.first

interface HomeRepository {
    suspend fun load(zoneOffsetMinutes: Int, hideDuplicates: Boolean = true): HomeModel
}

class HomeRepositoryImpl(
    private val library: LibraryDao,
    private val playlists: PlaylistDao,
    private val clock: () -> Long,
    private val pinned: PinnedFolderDao,
) : HomeRepository {
    override suspend fun load(zoneOffsetMinutes: Int, hideDuplicates: Boolean): HomeModel {
        val now = clock()
        val hour = localHour(now, zoneOffsetMinutes)
        return buildHome(read(now, hideDuplicates), hour)
    }

    @Suppress("UNUSED_PARAMETER") // Home shelves always dedupe; the library switch is not applied.
    private suspend fun read(now: Long, hideDuplicates: Boolean): HomeInput {
        val hidden = library.hiddenItems()
        val allCopies = library.observeCopies().first()
        val copies = allCopies.filter { hidden.isEmpty() || !it.excludedBy(hidden) }
        if (copies.isEmpty()) {
            return HomeInput(emptyList(), emptyList(), emptyList(), emptyList(), now)
        }
        val artistOf = library.copyArtistLinks()
            .groupBy { it.copyId }
            .mapValues { (_, rows) -> rows.minBy { it.position }.artistId }
        val stats = playlists.allStats().associateBy { it.clusterKey }
        val favorites = playlists.allFavorites().associateBy { it.clusterKey }
        val visibleAlbums = copies.mapNotNull { it.albumId }.toSet()
        val albumRows = library.observeAlbumRows().first().mapNotNull { row ->
            if (hidden.isNotEmpty() && row.id !in visibleAlbums) return@mapNotNull null
            HomeAlbum(
                id = row.id,
                title = displayCredit(row.title),
                artistName = ArtistNameParser.creditLine(row.artistName),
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
        val tracks = attributeClusterPlayCount(
            fillClusterFaces(copies.map { row -> row.toHomeTrack(artistOf, stats, favorites) }),
        )
        val plays = playlists.history().map { HomePlay(it.clusterKey, it.playedAtMs) }
        return HomeInput(
            tracks = tracks,
            albums = albumRows,
            playlists = lists,
            plays = plays,
            nowMs = now,
            pinned = shownPins(allCopies, copies),
        )
    }

    private suspend fun shownPins(allCopies: List<StoredCopyRow>, visible: List<StoredCopyRow>): List<PinnedFolder> {
        val keys = visiblePinKeys(visible, allCopies)
        return pinned.all().mapNotNull { row ->
            val kind = PinnedFolderKind.fromStorage(row.kind) ?: return@mapNotNull null
            PinnedFolder(
                key = row.folderKey,
                kind = kind,
                displayName = row.displayName,
                position = row.position,
                pinnedAtMs = row.pinnedAt,
            )
        }.let { pins -> shownPinned(pins, keys) }.map { pin ->
            val face = pinFace(visible, allCopies, pin)
            pin.copy(albumIds = face.albumIds, songCount = face.songCount, parentPath = folderParentLine(pin.key))
        }
    }
}

private fun displayCredit(raw: String): String {
    if (raw == UNKNOWN_CREDIT_BUCKET) return raw
    return DisplayMetadataNormalizer.clean(raw)
}

private fun StoredCopyRow.toHomeTrack(
    artistOf: Map<String, String>,
    stats: Map<String, PlayStatsEntity>,
    favorites: Map<String, FavoriteEntity>,
): HomeTrack {
    val cluster = clusterId ?: id
    val stat = stats[cluster]
    val favorite = favorites[cluster]
    val shown = DisplayMetadataNormalizer.present(title, artistDisplay, albumDisplay, displayPath)
    val displayTitle = songDisplayTitle(title, displayPath, id).ifBlank {
        shown.title.takeUnless { it == id || isRawMediaLabel(it) }.orEmpty()
    }
    return HomeTrack(
        copyId = id,
        clusterKey = cluster,
        title = displayTitle,
        artistName = if (artistDisplay == UNKNOWN_CREDIT_BUCKET) {
            UNKNOWN_CREDIT_BUCKET
        } else {
            ArtistNameParser.creditLine(shown.artist).orEmpty()
        },
        artistId = ArtistNameParser.primaryLibraryId(artistDisplay, shown.artist, artistOf[id]),
        albumId = albumId,
        albumTitle = if (albumDisplay == UNKNOWN_CREDIT_BUCKET) {
            UNKNOWN_CREDIT_BUCKET
        } else {
            shown.album.ifBlank { null }
        },
        genre = null,
        addedAtMs = addedAtMs,
        playCount = stat?.playCount ?: 0,
        lastPlayedAtMs = stat?.lastPlayedAtMs,
        favoritedAtMs = favorite?.favoritedAtMs,
        mediaStoreAlbumId = mediaStoreAlbumId,
        mediaStoreId = mediaStoreId,
        telegram = sourceKind == "telegram" || sourceKind == "telegram_downloaded" ||
            isTelegramSource(sourceKind, displayPath, relativeFolder),
        folder = relativeFolder?.trim().orEmpty(),
        preferred = clusterId == null || preferredCopyId == null || preferredCopyId == id,
    )
}

/** A raw media id on one copy uses a sibling's display title and cover ids. */
private fun fillClusterFaces(tracks: List<HomeTrack>): List<HomeTrack> {
    if (tracks.size < 2) return tracks
    data class Face(val title: String, val albumId: Long?, val mediaId: Long?)
    val faces = HashMap<String, Face>()
    for (track in tracks) {
        val current = faces[track.clusterKey]
        val title = when {
            current != null && current.title.isNotEmpty() && !isRawMediaLabel(current.title) -> current.title
            track.title.isNotEmpty() && !isRawMediaLabel(track.title) -> track.title
            current?.title?.isNotEmpty() == true -> current.title
            else -> track.title
        }
        faces[track.clusterKey] = Face(
            title = title,
            albumId = current?.albumId ?: track.mediaStoreAlbumId,
            mediaId = current?.mediaId ?: track.mediaStoreId,
        )
    }
    return tracks.map { track ->
        val face = faces[track.clusterKey] ?: return@map track
        track.copy(
            title = face.title.ifBlank { track.title },
            mediaStoreAlbumId = track.mediaStoreAlbumId ?: face.albumId,
            mediaStoreId = track.mediaStoreId ?: face.mediaId,
        )
    }
}

/**
 * A cluster stores one play count and the loader copies it onto every member.
 * Keep that count on the same row [dedupeHomeShelf] will keep, so a later sum
 * does not count the cluster twice.
 */
private fun attributeClusterPlayCount(tracks: List<HomeTrack>): List<HomeTrack> {
    if (tracks.size < 2) return tracks
    val groups = LinkedHashMap<String, MutableList<Int>>()
    tracks.forEachIndexed { index, track ->
        groups.getOrPut(track.clusterKey) { mutableListOf() }.add(index)
    }
    val playCount = IntArray(tracks.size)
    for (indices in groups.values) {
        val pool = indices.filter { tracks[it].preferred }.ifEmpty { indices }
        val keeper = pool.maxWith(
            compareBy<Int> { tracks[it].lastPlayedAtMs ?: tracks[it].addedAtMs }.thenBy { it },
        )
        playCount[keeper] = indices.maxOf { tracks[it].playCount }
    }
    return tracks.mapIndexed { index, track ->
        if (track.playCount == playCount[index]) track else track.copy(playCount = playCount[index])
    }
}
