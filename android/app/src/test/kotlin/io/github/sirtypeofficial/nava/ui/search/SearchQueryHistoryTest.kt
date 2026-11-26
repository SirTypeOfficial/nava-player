// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import io.github.sirtypeofficial.nava.library.LibrarySearch
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.runVmTest
import io.github.sirtypeofficial.nava.ui.sampleRow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchQueryHistoryTest {
    @Test
    fun enterStoresTheQueryAndDoesNotRecordAPick() = runVmTest {
        val repository = FakeLibraryRepository()
        repository.searchResult = LibrarySearch(
            songs = listOf(sampleRow("ms:1", "Alz")),
            albums = emptyList(),
            artists = emptyList(),
        )
        val settings = FakeSettings(true)
        val viewModel = SearchViewModel(repository, FakePlayerController(), settings)
        advanceUntilIdle()
        viewModel.onQueryChange("ALZ")
        advanceUntilIdle()
        assertTrue(settings.searchHistory.first().isEmpty())
        assertTrue(settings.searchPicks.first().isEmpty())
        viewModel.submitQuery()
        advanceUntilIdle()
        assertEquals(listOf("ALZ"), settings.searchHistory.first())
        assertTrue(settings.searchPicks.first().isEmpty())
        assertTrue(repository.searches.isNotEmpty())
        assertTrue(repository.searches.all { it.first == "ALZ" })
        viewModel.removeRecent("ALZ")
        advanceUntilIdle()
        assertTrue(settings.searchHistory.first().isEmpty())
        viewModel.submitQuery()
        advanceUntilIdle()
        viewModel.clearRecent()
        advanceUntilIdle()
        assertTrue(settings.searchHistory.first().isEmpty())
    }
}
