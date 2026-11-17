// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.settings.FolderSort
import io.github.sirtypeofficial.nava.ui.settings.folderDisplayName
import io.github.sirtypeofficial.nava.ui.settings.shortenFolderPath
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.settings.SongSortField
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import io.github.sirtypeofficial.nava.ui.sampleRow
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryFoldersTest {
    private val collator = folderCollator(Locale.US)

    @Test
    fun aggregatesCountsCoversAndHonoursFolderRules() {
        val rock = listOf(1L, 1L, 2L, 3L, 4L, 5L).mapIndexed { index, album ->
            song(id = "r$index", folder = "Music/Rock", album = album, added = if (index == 1) 40 else index.toLong())
        }
        val rows = rock + song("pod", "Podcasts", album = 9) + song("down", "Downloads", media = 7)
        val visible = aggregateFolders(
            rows,
            LibraryScanFilter(includeFolders = setOf("Music"), excludeFolders = setOf("Podcasts")),
        )
        assertEquals(listOf("Music/Rock"), visible.map { it.path })
        val folder = visible.single()
        assertEquals("Rock", folder.name)
        assertEquals(6, folder.songCount)
        assertEquals(40L, folder.newestAddedMs)
        assertEquals(listOf(1L, 2L, 3L, 4L), folder.covers.map { it.albumId })
        assertTrue(
            aggregateFolders(
                rows,
                LibraryScanFilter(includeFolders = setOf("Music"), excludeFolders = setOf("Music")),
            ).isEmpty(),
        )
        val fileCover = aggregateFolders(listOf(song("down", "Downloads", media = 7)), LibraryScanFilter())
        assertEquals(7L, fileCover.single().covers.single().mediaStoreId)
        assertEquals(null, fileCover.single().covers.single().albumId)
    }

    @Test
    fun sameNameFoldersKeepDistinctParents() {
        val sd = folderSecondary("storage/ABCD-1234/Songs/Music", "Internal storage")
        val telegram = folderSecondary("Telegram/Music", "Internal storage")
        assertEquals("Music", folderDisplayName(shortenFolderPath("storage/ABCD-1234/Songs/Music"), "Internal storage"))
        assertEquals("Music", folderDisplayName(shortenFolderPath("Telegram/Music"), "Internal storage"))
        assertTrue(sd.isNotBlank())
        assertTrue(telegram.isNotBlank())
        assertTrue(sd != telegram)
    }

    @Test
    fun sortsNamesCountsAndRecentAdditions() {
        val folders = listOf(
            LibraryFolder("Music/Beta", "Beta", songCount = 1, newestAddedMs = 50, covers = emptyList()),
            LibraryFolder("Music/alpha", "alpha", songCount = 4, newestAddedMs = 10, covers = emptyList()),
        )
        assertEquals(listOf("alpha", "Beta"), sortFolders(folders, FolderSort.NameAsc, collator).map { it.name })
        assertEquals(listOf("Beta", "alpha"), sortFolders(folders, FolderSort.NameDesc, collator).map { it.name })
        assertEquals(listOf("alpha", "Beta"), sortFolders(folders, FolderSort.SongCount, collator).map { it.name })
        assertEquals(listOf("Beta", "alpha"), sortFolders(folders, FolderSort.RecentlyAdded, collator).map { it.name })
    }

    @Test
    fun folderSortOrdersByPathThenNaturalFileNameAndGroups() {
        val ten = song("10", "Music/A", file = "Music/A/track10.mp3")
        val two = song("2", "Music/A", file = "Music/A/track2.mp3")
        val other = song("b", "Music/B", file = "Music/B/a.mp3")
        val sorted = sortedSongs(listOf(other, ten, two), SongSort(SongSortField.Folder), collator)
        assertEquals(listOf("2", "10", "b"), sorted.map { it.copy.id.value })
        assertTrue(startsFolderGroup(null, sorted[0], atStart = true))
        assertFalse(startsFolderGroup(sorted[0], sorted[1], atStart = false))
        assertTrue(startsFolderGroup(sorted[1], sorted[2], atStart = false))
        assertEquals("A", folderGroupTitle(songFolder(sorted[0]), "Internal storage"))
        assertEquals("B", folderGroupTitle(songFolder(sorted[2]), "Internal storage"))
    }
}

private fun song(
    id: String,
    folder: String,
    album: Long? = null,
    media: Long? = null,
    added: Long = 0,
    file: String? = null,
) = sampleRow(id, id, folder = folder).let { row ->
    row.copy(
        locatorSummary = file ?: "$folder/$id.mp3",
        mediaStoreAlbumId = album,
        mediaStoreId = media,
        copy = row.copy.copy(addedAtEpochMs = added),
    )
}
