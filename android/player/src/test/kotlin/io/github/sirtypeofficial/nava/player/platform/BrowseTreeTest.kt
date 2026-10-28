// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowseTreeTest {
    private val labels = BrowseLabels.English

    @Test
    fun emptyLibraryStillHasTheRootAndHomeNodes() {
        val root = browseChildren(BrowseNode.Root, BrowseCatalog(), labels)
        assertEquals(
            listOf("home", "playlists", "albums", "artists", "songs", "favorites"),
            root.map { it.id },
        )
        assertEquals(BrowseChildStyle.CategoryList, browseEntry(BrowseNode.Root, BrowseCatalog(), labels)!!.childStyle)
        assertEquals(BrowseChildStyle.Grid, root.first { it.id == "albums" }.childStyle)
        assertEquals(BrowseChildStyle.Grid, root.first { it.id == "artists" }.childStyle)
        assertEquals(BrowseChildStyle.List, root.first { it.id == "songs" }.childStyle)
        val home = browseChildren(BrowseNode.Home, BrowseCatalog(), labels)
        assertEquals(listOf("home:recent", "home:most", "home:added"), home.map { it.id })
        assertTrue(browseChildren(BrowseNode.Songs, BrowseCatalog(), labels).isEmpty())
        assertTrue(browseChildren(BrowseNode.Albums, BrowseCatalog(), labels).isEmpty())
        assertTrue(browseChildren(BrowseNode.Favorites, BrowseCatalog(), labels).isEmpty())
    }

    @Test
    fun songsPageAndFlagsIncludeTelegramCopies() {
        val songs = List(5) { index ->
            BrowseSong(copyId = "s$index", title = "T$index", artist = "Ada", artworkUri = null)
        } + BrowseSong("tg:device:4:8", "Wire", "Chat", null)
        val entries = browseChildren(BrowseNode.Songs, BrowseCatalog(songs = songs), labels)
        val page = pageSlice(entries, page = 1, pageSize = 2)
        assertEquals(listOf("s2", "s3"), page.map { (BrowseMediaIds.decode(it.id) as BrowseNode.Song).copyId })
        val telegram = entries.last()
        assertTrue(telegram.playable)
        assertFalse(telegram.browsable)
        assertNull(telegram.childStyle)
        assertEquals("tg:device:4:8", (BrowseMediaIds.decode(telegram.id) as BrowseNode.Song).copyId)
        assertEquals(listOf(1, 2, 3), pageSlice(listOf(1, 2, 3), page = 0, pageSize = Int.MAX_VALUE))
        assertTrue(pageSlice(listOf(1), page = 1, pageSize = Int.MAX_VALUE).isEmpty())
        assertTrue(pageSlice(listOf(1, 2), page = -1, pageSize = 1).isEmpty())
        assertTrue(pageSlice(listOf(1), page = 0, pageSize = 0).isEmpty())
        assertTrue(pageSlice(listOf(1), page = 5, pageSize = 10).isEmpty())
    }

    @Test
    fun albumGridItemKeepsArtworkAndSongPlayUsesTheAlbumQueue() {
        val songs = listOf(
            BrowseSong("a", "A", "Ada", null),
            BrowseSong("b", "B", "Ada", null),
        )
        val album = BrowseAlbum("123", "Blue", "Ada", "content://media/external/audio/albumart/3", songs)
        val listed = browseChildren(BrowseNode.Albums, BrowseCatalog(albums = listOf(album)), labels).single()
        assertEquals("album:123", listed.id)
        assertTrue(listed.browsable)
        assertTrue(listed.playable)
        assertEquals(BrowseChildStyle.List, listed.childStyle)
        assertEquals("content://media/external/audio/albumart/3", listed.artworkUri)
        val plan = browsePlayPlan(BrowseNode.Song("b", QueueParent.Album("123")), BrowseCatalog(albums = listOf(album)))
        assertEquals(1, plan!!.startIndex)
        assertEquals(listOf("a", "b"), plan.songs.map { it.copyId })
        assertNull(browsePlayPlan(BrowseNode.Album("missing"), BrowseCatalog()))
        val alone = browsePlayPlan(
            BrowseNode.Song("z", QueueParent.Album("123")),
            BrowseCatalog(albums = listOf(album)),
        )
        assertEquals(listOf("z"), alone!!.songs.map { it.copyId })
    }

    @Test
    fun shelfAndSearchPlansStartAtTheChosenSong() {
        val recent = browsePlayPlan(
            BrowseNode.RecentlyPlayed,
            BrowseCatalog(recent = listOf(BrowseSong("r", "R", null, null))),
        )
        assertEquals("r", recent!!.songs.single().copyId)
        val search = browsePlayPlan(
            BrowseNode.Song("t", QueueParent.Search("blue")),
            BrowseCatalog(
                searchSongs = listOf(BrowseSong("s", "S", null, null), BrowseSong("t", "T", null, null)),
            ),
        )
        assertEquals(1, search!!.startIndex)
        val hits = searchEntries(
            SearchHits(
                songs = listOf(BrowseSong("s", "S", null, null)),
                albums = listOf(BrowseAlbum("9", "Blue", null, null)),
                artists = listOf(BrowseArtist("ada", "Ada")),
            ),
            query = "blue",
            limit = 2,
        )
        assertEquals(2, hits.size)
        assertEquals(BrowseMediaType.Song, hits[0].mediaType)
        assertEquals(BrowseMediaType.Album, hits[1].mediaType)
    }
}
