// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pre-written acceptance test for 0.8.5 item p10 (owner backlog #10). Agents must not edit.
 * Folders screen: swipe a folder RIGHT to pin it (or unpin it if it is pinned). Swipe left does nothing.
 * Pinned folders sit on top with a pin icon and stay pinned after the app restarts (stored in pinned_folders).
 */
class FolderPinsTest {
    private fun folder(path: String) = LibraryFolder(path, path.substringAfterLast('/'), 3, 0L, emptyList())

    @Test
    fun onlyARightSwipePastTheThresholdToggles() {
        assertTrue(folderSwipeTogglesPin(120f, 0f, 96f))
        assertTrue(folderSwipeTogglesPin(96f, 10f, 96f))
        assertFalse(folderSwipeTogglesPin(95f, 0f, 96f))
        assertFalse(folderSwipeTogglesPin(-300f, 0f, 96f))
        assertFalse(folderSwipeTogglesPin(120f, 200f, 96f))
    }

    @Test
    fun pinnedFoldersComeFirstInPinOrderAndTheRestKeepTheirOrder() {
        val folders = listOf(folder("Music/A"), folder("Music/B"), folder("Music/C"), folder("Download/D"))
        val ordered = pinnedFoldersFirst(folders, listOf("Download/D", "/Music/B/"))
        assertEquals(listOf("Download/D", "Music/B", "Music/A", "Music/C"), ordered.map { it.path })
    }

    @Test
    fun pinsOfFoldersThatAreGoneAreIgnored() {
        val folders = listOf(folder("Music/A"), folder("Music/B"))
        assertEquals(listOf("Music/A", "Music/B"), pinnedFoldersFirst(folders, listOf("Gone/X")).map { it.path })
        assertEquals(folders, pinnedFoldersFirst(folders, emptyList()))
    }

    @Test
    fun duplicatePinsShowTheFolderOnce() {
        val folders = listOf(folder("Music/A"), folder("Music/B"))
        val ordered = pinnedFoldersFirst(folders, listOf("Music/B", "Music/B/"))
        assertEquals(listOf("Music/B", "Music/A"), ordered.map { it.path })
    }

    @Test
    fun pinnedStateUsesTheNormalisedKey() {
        assertTrue(isFolderPinned(folder("Music/A"), listOf("/Music/A/")))
        assertFalse(isFolderPinned(folder("Music/A"), listOf("Music/AB")))
    }
}
