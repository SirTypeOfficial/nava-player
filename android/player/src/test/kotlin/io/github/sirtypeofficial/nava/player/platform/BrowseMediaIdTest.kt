// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BrowseMediaIdTest {
    @Test
    fun shortIdsRoundTrip() {
        assertEquals(BrowseNode.Album("123"), BrowseMediaIds.decode("album:123"))
        assertEquals("album:123", BrowseMediaIds.encode(BrowseNode.Album("123")))
        assertEquals(BrowseNode.Playlist("4"), BrowseMediaIds.decode("playlist:4"))
        assertEquals("playlist:4", BrowseMediaIds.encode(BrowseNode.Playlist("4")))
        assertEquals(BrowseNode.Song("55", QueueParent.Songs), BrowseMediaIds.decode("song:55"))
        assertEquals("song:55", BrowseMediaIds.encode(BrowseNode.Song("55", QueueParent.Songs)))
    }

    @Test
    fun copyIdsAndParentsRoundTrip() {
        val node = BrowseNode.Song(
            copyId = "ms:external:7",
            queue = QueueParent.Album("album:ada:blue"),
        )
        val encoded = BrowseMediaIds.encode(node)
        assertEquals(node, BrowseMediaIds.decode(encoded))
        assertEquals(
            "song:ms%3Aexternal%3A7:album:album%3Aada%3Ablue",
            encoded,
        )
        val search = BrowseNode.Song("tg:device:1:2", QueueParent.Search("home:recent"))
        assertEquals(search, BrowseMediaIds.decode(BrowseMediaIds.encode(search)))
    }

    @Test
    fun explicitSongsParentDecodesAndCanonicalizes() {
        val node = BrowseMediaIds.decode("song:55:songs")
        assertEquals(BrowseNode.Song("55", QueueParent.Songs), node)
        assertEquals("song:55", BrowseMediaIds.encode(node!!))
    }

    @Test
    fun rejectsEmptyAndBrokenIds() {
        assertNull(BrowseMediaIds.decode(""))
        assertNull(BrowseMediaIds.decode("nope"))
        assertNull(BrowseMediaIds.decode("album:"))
        assertNull(BrowseMediaIds.decode("song:"))
        assertNull(BrowseMediaIds.decode("song:%zz"))
        assertNull(BrowseMediaIds.decode("song:55:album:"))
    }
}
