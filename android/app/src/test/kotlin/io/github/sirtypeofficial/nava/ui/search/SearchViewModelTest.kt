// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import androidx.paging.testing.asSnapshot
import io.github.sirtypeofficial.nava.library.LibrarySearch
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.runVmTest
import io.github.sirtypeofficial.nava.ui.sampleRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Planner-approved replacement for item s3 (query history -> picked songs). Agents must not edit. */
class SearchViewModelTest {
    @Test
    fun `debounces the query then plays the tapped song`() = runVmTest {
        val repository = FakeLibraryRepository()
        repository.searchResult = LibrarySearch(
            songs = listOf(sampleRow("ms:1", "One"), sampleRow("ms:2", "Two")),
            albums = emptyList(),
            artists = emptyList(),
        )
        val player = FakePlayerController()
        val viewModel = SearchViewModel(repository, player, FakeSettings(true))
        advanceUntilIdle()
        viewModel.onQueryChange("a")
        advanceTimeBy(150)
        viewModel.onQueryChange("ab")
        advanceTimeBy(199)
        assertTrue(repository.searches.isEmpty())
        advanceTimeBy(1)
        advanceUntilIdle()
        assertEquals(listOf("ab" to true), repository.searches)
        assertEquals(2, viewModel.state.value.songCount)
        assertEquals(listOf("One", "Two"), viewModel.songs.asSnapshot().map { it.copy.title })
        viewModel.playAt(1)
        val request = player.plays.single()
        assertEquals(1, request.startIndex)
        assertEquals(listOf(CopyId("ms:1"), CopyId("ms:2")), request.copyIds)
        viewModel.clear()
        advanceUntilIdle()
        assertEquals("", viewModel.state.value.query)
        assertEquals(0, viewModel.state.value.songCount)
        assertTrue(viewModel.songs.asSnapshot().isEmpty())
    }

    @Test
    fun `playing a result remembers the picked song and never the typed query`() = runVmTest {
        val alz = sampleRow("ms:1", "Alz", artist = "Ana")
        val beta = sampleRow("ms:2", "Beta", artist = "Bo")
        val repository = FakeLibraryRepository(songsFlow = MutableStateFlow(listOf(alz, beta)))
        repository.searchResult = LibrarySearch(songs = listOf(alz, beta), albums = emptyList(), artists = emptyList())
        val settings = FakeSettings(true)
        val player = FakePlayerController()
        val viewModel = SearchViewModel(repository, player, settings)
        advanceUntilIdle()
        viewModel.onQueryChange("A")
        advanceTimeBy(50)
        viewModel.onQueryChange("ALZ")
        advanceUntilIdle()
        assertTrue(settings.searchPicks.first().isEmpty())
        viewModel.playAt(0)
        advanceUntilIdle()
        viewModel.playAt(1)
        advanceUntilIdle()
        assertEquals(listOf("ms:2", "ms:1"), settings.searchPicks.first())
        assertTrue(settings.searchHistory.first().isEmpty())
        assertEquals(
            listOf(PickedSong("ms:2", "Beta", "Bo"), PickedSong("ms:1", "Alz", "Ana")),
            viewModel.state.value.picks,
        )
    }

    @Test
    fun `picks play, drop deleted songs, remove one and clear all`() = runVmTest {
        val alz = sampleRow("ms:1", "Alz")
        val beta = sampleRow("ms:2", "Beta")
        val repository = FakeLibraryRepository(songsFlow = MutableStateFlow(listOf(alz, beta)))
        val settings = FakeSettings(true)
        settings.rememberSearchPick("ms:1")
        settings.rememberSearchPick("ms:gone")
        settings.rememberSearchPick("ms:2")
        val player = FakePlayerController()
        val viewModel = SearchViewModel(repository, player, settings)
        advanceUntilIdle()
        assertEquals(listOf("Beta", "Alz"), viewModel.state.value.picks.map { it.title })
        viewModel.playPick(1)
        advanceUntilIdle()
        val request = player.plays.single()
        assertEquals(CopyId("ms:1"), request.copyIds[request.startIndex])
        viewModel.removePick("ms:2")
        advanceUntilIdle()
        assertEquals(listOf("ms:1"), viewModel.state.value.picks.map { it.copyId })
        viewModel.clearPicks()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.picks.isEmpty())
        assertTrue(settings.searchPicks.first().isEmpty())
    }
}
