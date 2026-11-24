// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Pre-written acceptance test for 0.8.5 item n11a (backlog #11). Agents must not edit.
 * Settings > Playback > Next up must be honoured wherever a song is tapped. Same folder, Same album and File name
 * order look at the WHOLE library (when the caller passes it), not only the songs visible on the current screen.
 * One test per mode, as the owner asked.
 */
class NextUpModesTest {
    // Library order as the Library screen sorts it.
    private val a1 = cand("a1", folder = "f1", album = "X", file = "10 a1.mp3")
    private val a2 = cand("a2", folder = "f1", album = "Y", file = "2 a2.mp3")
    private val b1 = cand("b1", folder = "f2", album = "X", file = "1 b1.mp3")
    private val a3 = cand("a3", folder = "f1", album = "X", file = "1 a3.mp3")
    private val c1 = cand("c1", folder = "f3", album = null, file = "c1.mp3")
    private val library = listOf(a1, a2, b1, a3, c1)

    @Test
    fun sameListPlaysTheScreenInItsOrder() {
        // tapped on an album screen showing album X
        val visible = listOf(b1, a3, a1)
        val built = QueueBuilder.build(a3, visible, NextUpRule.SameContext, library)
        assertEquals(listOf("b1", "a3", "a1"), built.ids)
        assertEquals(1, built.startIndex)
    }

    @Test
    fun sameFolderPlaysTheWholeFolderFromTheLibrary() {
        // tapped on an album screen: folder f1 also has a2, which is not on this screen
        val visible = listOf(b1, a3, a1)
        val built = QueueBuilder.build(a3, visible, NextUpRule.SameFolder, library)
        assertEquals(listOf("a1", "a2", "a3"), built.ids)
        assertEquals(2, built.startIndex)
    }

    @Test
    fun sameAlbumPlaysTheWholeAlbumFromTheLibrary() {
        // tapped in folder f1: album X also has b1 in folder f2
        val visible = listOf(a3, a2, a1)
        val built = QueueBuilder.build(a1, visible, NextUpRule.SameAlbum, library)
        assertEquals(listOf("a1", "b1", "a3"), built.ids)
        assertEquals(0, built.startIndex)
    }

    @Test
    fun fileNameOrderSortsTheTappedFolderNaturally() {
        val visible = listOf(b1, a3, a1)
        val built = QueueBuilder.build(a1, visible, NextUpRule.FileNameOrder, library)
        assertEquals(listOf("a3", "a2", "a1"), built.ids)
        assertEquals(2, built.startIndex)
    }

    @Test
    fun wholeLibraryPlaysEverything() {
        val visible = listOf(a3)
        val built = QueueBuilder.build(a3, visible, NextUpRule.WholeLibrary, library)
        assertEquals(listOf("a1", "a2", "b1", "a3", "c1"), built.ids)
        assertEquals(3, built.startIndex)
    }

    @Test
    fun songWithoutAlbumOrFolderKeyPlaysAlone() {
        val built = QueueBuilder.build(c1, listOf(c1, a1), NextUpRule.SameAlbum, library)
        assertEquals(listOf("c1"), built.ids)
        val loose = cand("loose", folder = null, album = null, file = "x.mp3")
        assertEquals(listOf("loose"), QueueBuilder.build(loose, listOf(loose), NextUpRule.SameFolder, library).ids)
        assertEquals(listOf("loose"), QueueBuilder.build(loose, listOf(loose), NextUpRule.FileNameOrder, library).ids)
    }

    @Test
    fun tappedSongMissingFromTheLibraryIsStillPlayed() {
        val fresh = cand("fresh", folder = "f1", album = "X", file = "0 fresh.mp3")
        val built = QueueBuilder.build(fresh, listOf(fresh), NextUpRule.SameFolder, library)
        assertEquals("fresh", built.ids[built.startIndex])
        assertEquals(listOf("a1", "a2", "a3", "fresh"), built.ids)
    }
}

private fun cand(id: String, folder: String?, album: String?, file: String) =
    QueueCandidate(id = id, albumKey = album, folderKey = folder, fileName = file)
