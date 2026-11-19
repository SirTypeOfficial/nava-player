// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.runVmTest
import io.github.sirtypeofficial.nava.ui.sampleRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.8.3 UI performance: opening Settings must not re-read the whole song table each time.
 * The view model is activity scoped; its state stays warm between visits and reads the songs once.
 */
class SettingsWarmStateTest {
    private class CountingRepository(
        private val fake: FakeLibraryRepository,
    ) : LibraryRepository by fake {
        var songCollections = 0
        override fun observeSongs(): Flow<List<LibraryRow>> = fake.observeSongs().onStart { songCollections++ }
    }

    @Test
    fun `songs are collected once for folders and shizuku counts`() = runVmTest {
        val repository = CountingRepository(FakeLibraryRepository(MutableStateFlow(listOf(sampleRow("ms:1", "One")))))
        val viewModel = SettingsViewModel(FakeSettings(), repository)
        val collector = launch { viewModel.state.collect {} }
        advanceUntilIdle()
        assertEquals(1, repository.songCollections)
        collector.cancel()
        advanceUntilIdle()
    }

    @Test
    fun `reopening settings after a minute reuses the warm state`() = runVmTest {
        val repository = CountingRepository(FakeLibraryRepository(MutableStateFlow(listOf(sampleRow("ms:1", "One")))))
        val viewModel = SettingsViewModel(FakeSettings(), repository)
        val first = launch { viewModel.state.collect {} }
        advanceUntilIdle()
        val warm = viewModel.state.value
        val before = repository.songCollections
        first.cancel()
        advanceTimeBy(60_000)
        advanceUntilIdle()
        val second = launch { viewModel.state.collect {} }
        advanceUntilIdle()
        assertEquals("no new song-table read when Settings opens again", before, repository.songCollections)
        assertEquals(warm, viewModel.state.value)
        assertTrue(repository.songCollections <= 1)
        second.cancel()
        advanceUntilIdle()
    }
}
