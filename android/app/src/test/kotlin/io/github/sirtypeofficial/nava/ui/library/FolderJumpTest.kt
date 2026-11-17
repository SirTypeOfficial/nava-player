// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import android.app.Application
import io.github.sirtypeofficial.nava.library.LibraryQuery
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.settings.SongSortField
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import io.github.sirtypeofficial.nava.ui.sampleRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class FolderJumpTest {
    @Test
    fun navigationArgumentRoundTripsPersianAndSpecialCharacters() {
        val argument = FolderJumpArgument(
            kind = FolderJumpKind.Local,
            folderKey = "موسیقی/آلبوم #1 & 100% + ?",
            copyId = "ms:external:42",
        )
        val route = goToFolderRoute(argument)
        val segment = route.removePrefix("goto/")
        assertEquals(argument, folderJumpFromRoute(segment))
        assertEquals(argument, folderJumpArgument(encodeFolderJump(argument)))
        assertEquals(argument, folderJumpArgument(android.net.Uri.encode(encodeFolderJump(argument))))
        val telegram = FolderJumpArgument(FolderJumpKind.Telegram, "chat:15", "tg:device:15:99")
        assertEquals(telegram, folderJumpFromRoute(goToFolderRoute(telegram).removePrefix("goto/")))
    }

    @Test
    fun decodeRejectsABrokenArgument() {
        assertNull(decodeFolderJump(""))
        assertNull(decodeFolderJump("l.onlyone"))
        assertNull(decodeFolderJump("x.%41.%42"))
        assertNull(decodeFolderJump("l..%41"))
    }

    @Test
    fun localFolderAndRemoteTelegramChooseDifferentScreens() {
        val local = goToFolderTarget("ms:external:1", remoteOnly = false, folder = "Music/Live")
        assertEquals(FolderJumpArgument(FolderJumpKind.Local, "Music/Live", "ms:external:1"), local)
        val remote = goToFolderTarget("tg:device:15:99", remoteOnly = true, folder = "")
        assertEquals(FolderJumpArgument(FolderJumpKind.Telegram, "chat:15", "tg:device:15:99"), remote)
        assertNull(goToFolderTarget("ms:external:1", remoteOnly = false, folder = " "))
        assertNull(goToFolderTarget("not-telegram", remoteOnly = true, folder = "Music"))
        val downloaded = goToFolderTarget("ms:external:2", remoteOnly = false, folder = "Music/Telegram")
        assertEquals(FolderJumpKind.Local, downloaded?.kind)
    }

    @Test
    fun hiddenOrExcludedFolderIsBlocked() {
        assertTrue(folderJumpBlocked("Music/Live", listOf("Music"), LibraryScanFilter()))
        assertFalse(folderJumpBlocked("Music/Live", emptyList(), LibraryScanFilter()))
        assertTrue(
            folderJumpBlocked(
                "Podcasts",
                emptyList(),
                LibraryScanFilter(excludeFolders = setOf("Podcasts")),
            ),
        )
        assertTrue(
            folderJumpBlocked(
                "Podcasts/A",
                emptyList(),
                LibraryScanFilter(includeFolders = setOf("Music")),
            ),
        )
        assertFalse(
            folderJumpBlocked(
                "Music/A",
                emptyList(),
                LibraryScanFilter(includeFolders = setOf("Music")),
            ),
        )
    }

    @Test
    fun jumpButtonShowsOnlyWhenTheTargetIsOffScreen() {
        assertFalse(showJumpToNowPlaying(null, 0, 4))
        assertFalse(showJumpToNowPlaying(2, -1, -1))
        assertFalse(showJumpToNowPlaying(0, 0, 4))
        assertFalse(showJumpToNowPlaying(4, 0, 4))
        assertTrue(showJumpToNowPlaying(5, 0, 4))
        assertTrue(showJumpToNowPlaying(1, 3, 8))
    }

    @Test
    fun jumpIndexUsesTheSortedFilteredListAndCountsHeaders() {
        val sorted = listOf("10-theta", "2-eta", "alpha", "dawn")
        assertEquals(1, jumpListIndex(sorted, "2-eta"))
        assertEquals(2, jumpListIndex(sorted, "2-eta") { it == 0 })
        assertEquals(5, jumpListIndex(sorted, "dawn") { it == 0 || it == 2 })
        assertNull(jumpListIndex(listOf("alpha", "dawn"), "2-eta"))
        assertEquals(0, songIndexWithHeaders(0))
        assertEquals(4, songIndexWithHeaders(3) { it == 0 })
    }

    @Test
    fun aClippedRowIsNotFullyInView() {
        assertTrue(rowFullyInView(0, 120, 0, 800))
        assertTrue(rowFullyInView(0, 800, 0, 800))
        assertFalse(rowFullyInView(-40, 160, 0, 800))
        assertFalse(rowFullyInView(760, 160, 0, 800))
        assertFalse(rowFullyInView(0, 0, 0, 800))
    }

    @Test
    fun copyPositionFollowsFileNameFolderAndTitleOrder() = runTest {
        val early = fileRow("a", "Zebra", "Music/B", "track10.mp3")
        val late = fileRow("b", "Alpha", "Music/A", "track2.mp3")
        val mid = fileRow("c", "Middle", "Music/A", "track3.mp3")
        val rows = listOf(early, late, mid)
        val library = io.github.sirtypeofficial.nava.ui.FakeLibraryRepository(MutableStateFlow(rows))
        val query = LibraryQuery()

        assertEquals(0, library.copyPosition(query, "b") { sorted(it, SongSortField.Title, false) })
        assertEquals(2, library.copyPosition(query, "a") { sorted(it, SongSortField.Title, false) })
        assertEquals(0, library.copyPosition(query, "a") { sorted(it, SongSortField.Title, true) })
        assertEquals(0, library.copyPosition(query, "b") { sorted(it, SongSortField.FileName, false) })
        assertEquals(2, library.copyPosition(query, "a") { sorted(it, SongSortField.FileName, false) })
        assertEquals(0, library.copyPosition(query, "b") { sorted(it, SongSortField.Folder, false) })
        assertEquals(2, library.copyPosition(query, "a") { sorted(it, SongSortField.Folder, false) })
        assertEquals(
            0,
            library.copyPosition(query, "b") { list -> list.sortedWith { left, right -> compareFileName(left, right) } },
        )
        assertNull(library.copyPosition(LibraryQuery(folderPrefix = "Other"), "b"))
        assertEquals(SourceKind.MediaStore, early.copy.source)
    }

    private fun sorted(
        rows: List<io.github.sirtypeofficial.nava.model.LibraryRow>,
        field: SongSortField,
        descending: Boolean,
    ) = sortedSongs(rows, SongSort(field, descending))

    private fun fileRow(id: String, title: String, folder: String, file: String) =
        sampleRow(id, title, folder = folder).copy(locatorSummary = "$folder/$file")
}
