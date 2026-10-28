// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowseActionsTest {
    @Test
    fun itemsThatAlreadyHaveUrisSkipTheLibrary() = runTest {
        val actions = BrowseActions(FakeBrowseLoader(onLoad = { error("library was touched") }))
        val resolved = actions.resolve(
            listOf(MediaRequest("ms:external:1", "content://media/external/audio/media/1", title = "Tone A")),
            startIndex = 0,
            startPositionMs = 15L,
        )
        assertTrue(resolved.passthrough)
        assertEquals(0, resolved.startIndex)
        assertEquals(15L, resolved.startPositionMs)
    }

    @Test
    fun oneSongResolvesItsAlbumQueue() = runTest {
        val songs = listOf(
            BrowseSong("a", "A", "Ada", null),
            BrowseSong("b", "B", "Ada", null),
            BrowseSong("tg:device:1:2", "Wire", "Ada", null),
        )
        val album = BrowseAlbum("album:ada:blue", "Blue", "Ada", "content://media/external/audio/albumart/4", songs)
        val actions = BrowseActions(
            FakeBrowseLoader(
                onLoad = { node ->
                    val albumNode = node is BrowseNode.Album ||
                        (node is BrowseNode.Song && node.queue is QueueParent.Album)
                    if (albumNode) BrowseCatalog(albums = listOf(album)) else BrowseCatalog()
                },
                onUris = { ids -> ids.associateWith { id -> "content://media/external/audio/media/$id" } },
            ),
        )
        val id = BrowseMediaIds.encode(BrowseNode.Song("b", QueueParent.Album(album.id)))
        val resolved = actions.resolve(listOf(MediaRequest(id, null)), startIndex = 0, startPositionMs = 99L)
        assertFalse(resolved.passthrough)
        assertEquals(listOf("a", "b", "tg:device:1:2"), resolved.tracks.map { it.mediaId })
        assertEquals(1, resolved.startIndex)
        assertEquals(0L, resolved.startPositionMs)
    }

    @Test
    fun missingPlaybackUriDoesNotStartADifferentSong() = runTest {
        val songs = listOf(BrowseSong("a", "A", null, null), BrowseSong("b", "B", null, null))
        val album = BrowseAlbum("1", "One", null, null, songs)
        val actions = BrowseActions(
            FakeBrowseLoader(
                onLoad = { BrowseCatalog(albums = listOf(album)) },
                onUris = { ids -> ids.filter { it != "b" }.associateWith { "content://x/$it" } },
            ),
        )
        val resolved = actions.resolve(listOf(MediaRequest("song:b:album:1", null)), 0, 0L)
        assertFalse(resolved.passthrough)
        assertTrue(resolved.tracks.isEmpty())
    }

    @Test
    fun searchIsLimitedAndBlankQueriesDoNotHitTheLoader() = runTest {
        var searched = false
        val actions = BrowseActions(
            FakeBrowseLoader(
                onSearch = { query, limit ->
                    searched = true
                    assertEquals("blue", query)
                    assertEquals(3, limit)
                    SearchHits(
                        songs = List(5) { BrowseSong("s$it", "Song $it", null, null) },
                        albums = listOf(BrowseAlbum("9", "Blue Album", null, null)),
                    )
                },
            ),
        )
        assertTrue(actions.search("  ", page = 0, pageSize = 10, limit = 3).isEmpty())
        assertFalse(searched)
        val page = actions.search("blue", page = 0, pageSize = 2, limit = 3)
        assertTrue(searched)
        assertEquals(2, page.size)
        assertEquals(
            BrowseMediaIds.encode(BrowseNode.Song("s0", QueueParent.Search("blue"))),
            page[0].id,
        )
    }

    @Test
    fun unknownParentIsRejectedAndSongsHonourThePage() = runTest {
        val actions = BrowseActions(
            FakeBrowseLoader(
                onLoad = {
                    BrowseCatalog(songs = List(5) { BrowseSong("$it", "T$it", null, null) })
                },
            ),
        )
        assertTrue(actions.children("nope", page = 0, pageSize = 10) is BrowseListResult.BadId)
        val page = actions.children("songs", page = 1, pageSize = 2) as BrowseListResult.Ok
        assertEquals(
            listOf("2", "3"),
            page.entries.map { (BrowseMediaIds.decode(it.id) as BrowseNode.Song).copyId },
        )
        val empty = actions.children("favorites", page = 0, pageSize = 10) as BrowseListResult.Ok
        assertTrue(empty.entries.isEmpty())
    }
}

private class FakeBrowseLoader(
    private val onLoad: (BrowseNode) -> BrowseCatalog = { BrowseCatalog() },
    private val onSearch: (String, Int) -> SearchHits = { _, _ -> SearchHits() },
    private val onUris: (List<String>) -> Map<String, String> = { emptyMap() },
) : BrowseLoader {
    override suspend fun load(node: BrowseNode): BrowseCatalog = onLoad(node)
    override suspend fun search(query: String, limit: Int): SearchHits = onSearch(query, limit)
    override suspend fun urisFor(copyIds: List<String>): Map<String, String> = onUris(copyIds)
    override fun labels(): BrowseLabels = BrowseLabels.English
}
