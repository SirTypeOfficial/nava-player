// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

internal interface BrowseLoader {
    suspend fun load(node: BrowseNode): BrowseCatalog
    suspend fun search(query: String, limit: Int): SearchHits
    suspend fun urisFor(copyIds: List<String>): Map<String, String>
    fun labels(): BrowseLabels
}

internal sealed interface BrowseListResult {
    data class Ok(val entries: List<BrowseEntry>) : BrowseListResult
    data object BadId : BrowseListResult
}

internal data class MediaRequest(val mediaId: String, val uri: String?)

internal data class ResolvedTrack(
    val mediaId: String,
    val uri: String,
    val title: String,
    val artist: String?,
    val artworkUri: String?,
)

internal data class ResolvedQueue(
    val tracks: List<ResolvedTrack>,
    val startIndex: Int,
    val startPositionMs: Long,
    val passthrough: Boolean,
)

internal class BrowseActions(private val loader: BrowseLoader) {
    fun labels(): BrowseLabels = loader.labels()

    suspend fun children(parentId: String, page: Int, pageSize: Int): BrowseListResult {
        val node = BrowseMediaIds.decode(parentId) ?: return BrowseListResult.BadId
        val entries = browseChildren(node, loader.load(node), loader.labels())
        return BrowseListResult.Ok(pageSlice(entries, page, pageSize))
    }

    suspend fun item(mediaId: String): BrowseEntry? {
        val node = BrowseMediaIds.decode(mediaId)
        if (node == null) {
            val song = loader.load(BrowseNode.Songs).songs.find { it.copyId == mediaId } ?: return null
            return browseEntry(BrowseNode.Song(song.copyId, QueueParent.Songs), BrowseCatalog(songs = listOf(song)), loader.labels())
        }
        return browseEntry(node, loader.load(node), loader.labels())
    }

    suspend fun search(query: String, page: Int, pageSize: Int, limit: Int = AUTO_SEARCH_LIMIT): List<BrowseEntry> {
        if (query.isBlank() || limit <= 0) return emptyList()
        val hits = loader.search(query, limit)
        return pageSlice(searchEntries(hits, query, limit), page, pageSize)
    }

    suspend fun resolve(requests: List<MediaRequest>, startIndex: Int, startPositionMs: Long): ResolvedQueue {
        if (requests.all { !it.uri.isNullOrBlank() }) {
            return ResolvedQueue(emptyList(), startIndex, startPositionMs, passthrough = true)
        }
        if (requests.size == 1) {
            return expand(requests[0].mediaId) ?: ResolvedQueue(emptyList(), 0, 0L, passthrough = false)
        }
        val tracks = ArrayList<ResolvedTrack>(requests.size)
        for (request in requests) {
            if (!request.uri.isNullOrBlank()) {
                tracks += ResolvedTrack(request.mediaId, request.uri, request.mediaId, null, null)
            } else {
                val one = expand(request.mediaId)?.let { queue -> queue.tracks.getOrNull(queue.startIndex) }
                if (one != null) tracks += one
            }
        }
        if (tracks.isEmpty()) return ResolvedQueue(emptyList(), 0, 0L, passthrough = false)
        val index = if (startIndex < 0) 0 else startIndex.coerceAtMost(tracks.lastIndex)
        return ResolvedQueue(tracks, index, 0L, passthrough = false)
    }

    private suspend fun expand(mediaId: String): ResolvedQueue? {
        val node = BrowseMediaIds.decode(mediaId) ?: BrowseNode.Song(mediaId, QueueParent.Songs)
        val plan = browsePlayPlan(node, loader.load(node)) ?: return null
        val uris = loader.urisFor(plan.songs.map { it.copyId })
        val startId = plan.songs.getOrNull(plan.startIndex)?.copyId ?: return null
        if (uris[startId] == null) return null
        val tracks = plan.songs.mapNotNull { song ->
            val uri = uris[song.copyId] ?: return@mapNotNull null
            ResolvedTrack(song.copyId, uri, song.title, song.artist, song.artworkUri)
        }
        val start = tracks.indexOfFirst { it.mediaId == startId }
        if (start < 0) return null
        return ResolvedQueue(tracks, start, 0L, passthrough = false)
    }
}
