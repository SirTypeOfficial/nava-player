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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
    fun `keystrokes are not recent searches until submit or a result`() = runVmTest {
        val repository = FakeLibraryRepository()
        repository.searchResult = LibrarySearch(songs = listOf(sampleRow("ms:1", "Alz")), albums = emptyList(), artists = emptyList())
        val settings = FakeSettings(true)
        val viewModel = SearchViewModel(repository, FakePlayerController(), settings)
        advanceUntilIdle()
        viewModel.onQueryChange("A")
        advanceUntilIdle()
        viewModel.onQueryChange("AL")
        advanceUntilIdle()
        viewModel.onQueryChange("ALZ")
        advanceUntilIdle()
        assertEquals(listOf("ALZ" to true), repository.searches)
        assertTrue(settings.searchHistory.first().isEmpty())
        viewModel.submitQuery()
        advanceUntilIdle()
        assertEquals(listOf("ALZ"), settings.searchHistory.first())
        viewModel.onQueryChange("AL")
        advanceUntilIdle()
        viewModel.playAt(0)
        advanceUntilIdle()
        assertEquals(listOf("AL", "ALZ"), settings.searchHistory.first())
    }
}
