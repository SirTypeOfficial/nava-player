// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.ClusterCopyRow
import io.github.sirtypeofficial.nava.database.PlaylistDao
import io.github.sirtypeofficial.nava.model.DisplayMetadataNormalizer

/** How many songs a Library smart row (Recently played / Recently added / Most played) opens. */
const val SMART_LIST_SCREEN_LIMIT: Int = 1000

data class SmartPlaylistRow(
    val clusterKey: String,
    val copyId: String,
    val title: String,
    val addedAtMs: Long,
    val sourceKind: String,
    val playCount: Int,
    val lastPlayedAtMs: Long?,
    val favoritedAtMs: Long?,
    val mediaStoreAlbumId: Long? = null,
    val mediaStoreId: Long? = null,
)

class SmartPlaylists(
    private val dao: PlaylistDao,
    private val indexedCopyIds: (suspend () -> Set<String>)? = null,
    private val clock: () -> Long,
) {
    constructor(dao: PlaylistDao, clock: () -> Long) : this(dao, null, clock)
    suspend fun recentlyPlayed(limit: Int = 100): List<SmartPlaylistRow> {
        val now = clock()
        return clusters(now)
            .filter { row ->
                val played = row.lastPlayedAtMs
                played != null && played <= now
            }
            .sortedWith(compareByDescending<SmartPlaylistRow> { it.lastPlayedAtMs ?: 0L }.thenBy { it.clusterKey })
            .take(limit)
    }

    suspend fun mostPlayed(limit: Int = 100): List<SmartPlaylistRow> {
        val now = clock()
        return clusters(now)
            .filter { it.playCount >= 1 && (it.lastPlayedAtMs ?: 0L) <= now }
            .sortedWith(
                compareByDescending<SmartPlaylistRow> { it.playCount }
                    .thenByDescending { it.lastPlayedAtMs ?: 0L }
                    .thenBy { it.clusterKey },
            )
            .take(limit)
    }

    suspend fun recentlyAdded(limit: Int = 100): List<SmartPlaylistRow> {
        val now = clock()
        return clusters(now)
            .sortedWith(compareByDescending<SmartPlaylistRow> { it.addedAtMs }.thenBy { it.clusterKey })
            .take(limit)
    }

    suspend fun favorites(): List<SmartPlaylistRow> {
        val now = clock()
        return clusters(now)
            .filter { row ->
                val marked = row.favoritedAtMs
                marked != null && marked <= now
            }
            .sortedWith(compareByDescending<SmartPlaylistRow> { it.favoritedAtMs ?: 0L }.thenBy { it.clusterKey })
    }

    suspend fun neverPlayed(limit: Int = 100): List<SmartPlaylistRow> {
        val now = clock()
        return clusters(now)
            .filter { it.playCount == 0 }
            .sortedWith(compareByDescending<SmartPlaylistRow> { it.addedAtMs }.thenBy { it.clusterKey })
            .take(limit)
    }

    /** Songs picked in Search, newest first as stored. Missing songs are skipped; one row per cluster. */
    suspend fun recentlyPicked(copyIds: List<String>): List<SmartPlaylistRow> {
        if (copyIds.isEmpty()) return emptyList()
        val byCluster = clusters(clock()).associateBy { it.clusterKey }
        val seen = HashSet<String>()
        val out = ArrayList<SmartPlaylistRow>(copyIds.size)
        for (id in copyIds) {
            val key = dao.clusterKeyOfCopy(id) ?: id
            if (!seen.add(key)) continue
            byCluster[key]?.let { out += it }
        }
        return out
    }

    private suspend fun clusters(now: Long): List<SmartPlaylistRow> {
        val stats = dao.allStats().associateBy { it.clusterKey }
        val favorites = dao.allFavorites().associateBy { it.clusterKey }
        val allowed = indexedCopyIds?.invoke()
        return dao.clusterCopies()
            .filter { it.addedAtMs <= now }
            .filter { allowed == null || it.copyId in allowed }
            .groupBy { it.clusterKey }
            .map { (key, members) ->
                val representative = members.firstOrNull { it.preferred != 0 } ?: members.minBy { it.copyId }
                val stat = stats[key]
                val favorite = favorites[key]
                val art = if (hasArtwork(representative)) representative else members.firstOrNull(::hasArtwork)
                SmartPlaylistRow(
                    clusterKey = key,
                    copyId = representative.copyId,
                    title = bestSongTitle(members),
                    addedAtMs = members.minOf { it.addedAtMs },
                    sourceKind = representative.sourceKind,
                    playCount = stat?.playCount ?: 0,
                    lastPlayedAtMs = stat?.lastPlayedAtMs,
                    favoritedAtMs = favorite?.favoritedAtMs,
                    mediaStoreAlbumId = art?.mediaStoreAlbumId,
                    mediaStoreId = art?.mediaStoreId,
                )
            }
    }
}

private fun hasArtwork(row: ClusterCopyRow): Boolean {
    val album = row.mediaStoreAlbumId ?: 0L
    val media = row.mediaStoreId ?: 0L
    return album != 0L || media != 0L
}

private fun bestSongTitle(members: List<ClusterCopyRow>): String {
    val labels = members.map { songDisplayTitle(it.title, it.fileName, it.copyId) }.filter { it.isNotEmpty() }
    return labels.firstOrNull { !isRawMediaLabel(it) } ?: labels.firstOrNull().orEmpty()
}

/**
 * A stored tag wins when it is a real title. A raw media id such as `mp3_89111` falls back to the
 * file's display title, then to the file name. The copy id itself is never shown.
 */
fun songDisplayTitle(storedTitle: String?, fileName: String?, mediaId: String): String {
    val cleaned = DisplayMetadataNormalizer.clean(storedTitle)
    if (usableSongTitle(cleaned, mediaId)) return cleaned
    val credited = DisplayMetadataNormalizer.fileCredit(fileName).title
    if (usableSongTitle(credited, mediaId)) return credited
    val stem = plainFileStem(fileName)
    if (stem.isNotEmpty() && stem != mediaId && !isRawMediaLabel(stem)) return stem
    if (stem.isNotEmpty() && stem != mediaId) return stem
    return ""
}

internal fun isRawMediaLabel(value: String): Boolean = RAW_MEDIA_ID.matches(value)

private fun usableSongTitle(value: String, mediaId: String): Boolean =
    value.isNotEmpty() && value != mediaId && !isRawMediaLabel(value)

private fun plainFileStem(fileName: String?): String {
    if (fileName.isNullOrBlank()) return ""
    val base = fileName.substringBefore('?').substringAfterLast('/').substringAfterLast('\\').trim()
    if (base.isEmpty()) return ""
    val dot = base.lastIndexOf('.')
    return (if (dot > 0) base.substring(0, dot) else base).trim()
}

private val RAW_MEDIA_ID = Regex("""(?i)^(?:mp3|flac|m4a|aac|ogg|opus|wav|alac|wma|ape)_+\d+$""")
