// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.runVmTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenItemsViewModelTest {
    @Test
    fun unhideRemovesOneAndUnhideAllClears() = runVmTest {
        val library = FakeLibraryRepository()
        val viewModel = HiddenItemsViewModel(library)
        val job = launch { viewModel.items.collect { } }
        advanceUntilIdle()
        library.hideSong("ms:external:1", 1, "One")
        advanceUntilIdle()
        val one = viewModel.items.value.single()
        assertEquals("SONG", one.kind)
        assertEquals("ms:1", one.key)
        viewModel.unhide(one)
        advanceUntilIdle()
        assertTrue(viewModel.items.value.isEmpty())
        library.hideFolder("Music/A", "A")
        library.hideSong("ms:external:2", 2, "Two")
        advanceUntilIdle()
        assertEquals(2, viewModel.items.value.size)
        viewModel.unhideAll()
        advanceUntilIdle()
        assertTrue(viewModel.items.value.isEmpty())
        job.cancel()
        advanceUntilIdle()
    }
}
