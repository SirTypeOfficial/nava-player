// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QueueBuilderTest {
    @Test
    fun sameContextKeepsTheVisibleOrder() {
        val built = QueueBuilder.build(track("b"), listOf(track("a"), track("b"), track("c")), NextUpRule.SameContext)
        assertEquals(listOf("a", "b", "c"), built.ids)
        assertEquals(1, built.startIndex)
    }

    @Test
    fun emptyVisibleListPlaysTheTappedTrack() {
        val tapped = track("only")
        NextUpRule.entries.forEach { rule ->
            val built = QueueBuilder.build(tapped, emptyList(), rule)
            assertEquals(listOf("only"), built.ids)
            assertEquals(0, built.startIndex)
        }
    }

    @Test
    fun tappedMissingFromTheListIsAppended() {
        val built = QueueBuilder.build(track("z"), listOf(track("a")), NextUpRule.SameContext)
        assertEquals(listOf("a", "z"), built.ids)
        assertEquals(1, built.startIndex)
    }

    @Test
    fun sameFolderKeepsOnlyThatFolder() {
        val tapped = track("b", folder = "f1")
        val visible = listOf(track("a", folder = "f1"), tapped, track("c", folder = "f2"))
        val built = QueueBuilder.build(tapped, visible, NextUpRule.SameFolder)
        assertEquals(listOf("a", "b"), built.ids)
        assertEquals(1, built.startIndex)
    }

    @Test
    fun sameFolderWithoutAKeyPlaysOnlyTheTappedTrack() {
        val built = QueueBuilder.build(track("a"), listOf(track("a"), track("b")), NextUpRule.SameFolder)
        assertEquals(listOf("a"), built.ids)
    }

    @Test
    fun sameAlbumKeepsOnlyThatAlbum() {
        val tapped = track("b", album = "al")
        val visible = listOf(track("a", album = "al"), tapped, track("c", album = "other"))
        val built = QueueBuilder.build(tapped, visible, NextUpRule.SameAlbum)
        assertEquals(listOf("a", "b"), built.ids)
        assertEquals(1, built.startIndex)
    }

    @Test
    fun fileNameOrderUsesNaturalSortInTheSameFolder() {
        val visible = listOf(
            track("10", folder = "f", file = "track10.mp3"),
            track("2", folder = "f", file = "track2.mp3"),
            track("1", folder = "f", file = "track1.mp3"),
            track("x", folder = "other", file = "track0.mp3"),
        )
        val built = QueueBuilder.build(visible[1], visible, NextUpRule.FileNameOrder)
        assertEquals(listOf("1", "2", "10"), built.ids)
        assertEquals(1, built.startIndex)
        assertTrue(naturalCompare("track2", "track10") < 0)
        assertTrue(naturalCompare("Track10", "track2") > 0)
    }

    @Test
    fun wholeLibraryUsesTheLibraryList() {
        val visible = listOf(track("album-only"))
        val library = listOf(track("a"), track("album-only"), track("z"))
        val built = QueueBuilder.build(visible[0], visible, NextUpRule.WholeLibrary, library)
        assertEquals(listOf("a", "album-only", "z"), built.ids)
        assertEquals(1, built.startIndex)
    }

    @Test
    fun wholeLibraryFallsBackToTheVisibleList() {
        val built = QueueBuilder.build(track("b"), listOf(track("a"), track("b")), NextUpRule.WholeLibrary)
        assertEquals(listOf("a", "b"), built.ids)
        assertEquals(1, built.startIndex)
    }

    @Test
    fun searchQueryIsNotPersistedAndFolderTokenIsNotThePath() {
        val path = "/storage/emulated/0/Music/secret"
        val folder = QueueContext.Folder(FolderIds.hash(path))
        assertNull(QueueContext.SearchResults("hidden query").persistedToken())
        val token = checkNotNull(folder.persistedToken())
        assertEquals("folder:${FolderIds.hash(path)}", token)
        assertFalse(token.contains("secret"))
        assertFalse(token.contains(path))
        assertEquals(NextUpRule.SameContext, NextUpRule.fromKey(null))
        assertEquals(NextUpRule.FileNameOrder, NextUpRule.fromKey(NextUpRule.FileNameOrder.storageKey()))
    }
}

private fun track(
    id: String,
    album: String? = null,
    folder: String? = null,
    file: String = "$id.mp3",
) = QueueCandidate(id, album, folder, file)
