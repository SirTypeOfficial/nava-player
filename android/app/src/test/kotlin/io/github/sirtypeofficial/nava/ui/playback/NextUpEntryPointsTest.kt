// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playback

import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.AlbumDetails
import io.github.sirtypeofficial.nava.library.LibrarySearch
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakePermissions
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.FakeScanner
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.library.AlbumDetailViewModel
import io.github.sirtypeofficial.nava.ui.library.LibraryViewModel
import io.github.sirtypeofficial.nava.ui.runVmTest
import io.github.sirtypeofficial.nava.ui.sampleRow
import io.github.sirtypeofficial.nava.ui.search.SearchViewModel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Next up is applied when the song is tapped. Same folder / same album use the library,
 * not only the rows on the current screen.
 */
class NextUpEntryPointsTest {
    @Test
    fun songsScreenSameFolderIncludesSongsHiddenByTheTelegramFilter() = runVmTest {
        val local = track("local", "Alpha", "Music/local.mp3")
        val telegram = track("tg", "Beta", "Music/tg.mp3", SourceKind.Telegram)
        val songs = MutableStateFlow(listOf(local, telegram))
        val settings = FakeSettings()
        settings.setNextUpRule(NextUpRule.SameFolder.storageKey())
        val player = FakePlayerController()
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(songs),
            player,
            FakePermissions(true),
            FakeScanner(),
            settings,
        )
        try {
            advanceUntilIdle()
            viewModel.setTelegramOnly(true)
            advanceUntilIdle()
            viewModel.play("tg")
            advanceUntilIdle()
            assertEquals(listOf("local", "tg"), player.plays.single().copyIds.map { it.value })
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }

    @Test
    fun albumScreenReadsSameFolderAtPlayTime() = runVmTest {
        val a1 = track("a1", "A1", "f1/a1.mp3", album = "X")
        val a2 = track("a2", "A2", "f1/a2.mp3", album = "Y")
        val b1 = track("b1", "B1", "f2/b1.mp3", album = "X")
        val repository = FakeLibraryRepository(MutableStateFlow(listOf(a1, a2, b1)))
        repository.albumDetails = AlbumDetails(
            album = Album(AlbumId("x"), "X", null, null, null, 2),
            tracks = listOf(a1, b1),
        )
        val settings = FakeSettings()
        val player = FakePlayerController()
        val viewModel = AlbumDetailViewModel(AlbumId("x"), repository, player, settings)
        try {
            advanceUntilIdle()
            settings.setNextUpRule(NextUpRule.SameFolder.storageKey())
            viewModel.playFrom(0)
            advanceUntilIdle()
            assertEquals(listOf("a1", "a2"), player.plays.single().copyIds.map { it.value })
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }

    @Test
    fun searchSameAlbumIncludesSongsMissingFromTheResults() = runVmTest {
        val a1 = track("a1", "A1", "f1/a1.mp3", album = "X")
        val b1 = track("b1", "B1", "f2/b1.mp3", album = "X")
        val repository = FakeLibraryRepository(MutableStateFlow(listOf(a1, b1)))
        repository.searchResult = LibrarySearch(listOf(a1), emptyList(), emptyList())
        val settings = FakeSettings()
        val player = FakePlayerController()
        val viewModel = SearchViewModel(repository, player, settings)
        try {
            advanceUntilIdle()
            viewModel.onQueryChange("a")
            advanceUntilIdle()
            settings.setNextUpRule(NextUpRule.SameAlbum.storageKey())
            viewModel.playAt(0)
            assertEquals(listOf("a1", "b1"), player.plays.single().copyIds.map { it.value })
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }
}

private fun track(
    id: String,
    title: String,
    path: String,
    source: SourceKind = SourceKind.MediaStore,
    album: String? = null,
): LibraryRow {
    val row = sampleRow(id, title).copy(locatorSummary = path)
    return row.copy(copy = row.copy.copy(source = source, album = album))
}
