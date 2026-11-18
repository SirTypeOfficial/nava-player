// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import io.github.sirtypeofficial.nava.library.HiddenItem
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
        assertEquals(
            "2 hidden",
            hiddenItemsCountText(
                viewModel.items.value.size,
                "Nothing hidden",
                "${viewModel.items.value.size} hidden",
            ),
        )
        assertEquals(listOf("A", "Two"), hiddenItemLabels(viewModel.items.value))
        viewModel.unhideAll()
        advanceUntilIdle()
        assertTrue(viewModel.items.value.isEmpty())
        job.cancel()
        advanceUntilIdle()
    }

    @Test
    fun hiddenSongIsListedAsSoonAsTheScreenExistsThenUnhideRestoresIt() = runVmTest {
        val library = FakeLibraryRepository()
        library.hideSong("copy-theta", 10L, "10 Theta")
        val viewModel = HiddenItemsViewModel(library)
        advanceUntilIdle()
        val listed = viewModel.items.value.single()
        assertEquals("SONG", listed.kind)
        assertEquals("10 Theta", listed.label)
        assertEquals(
            "1 hidden",
            hiddenItemsCountText(viewModel.items.value.size, "Nothing hidden", "1 hidden"),
        )
        viewModel.unhide(listed)
        advanceUntilIdle()
        assertTrue(viewModel.items.value.isEmpty())
        assertTrue(library.hiddenSnapshot().isEmpty())
    }

    @Test
    fun countTextIsNothingHiddenOrTheNumber() {
        assertEquals("Nothing hidden", hiddenItemsCountText(0, "Nothing hidden", "0 hidden"))
        assertEquals("2 hidden", hiddenItemsCountText(2, "Nothing hidden", "2 hidden"))
        val rows = listOf(
            HiddenItem(1, "FOLDER", "Music/A", "A", 0),
            HiddenItem(2, "SONG", "ms:1", "One", 0),
        )
        assertEquals(listOf("A", "One"), hiddenItemLabels(rows))
        assertEquals("2 hidden", hiddenItemsCountText(rows.size, "Nothing hidden", "${rows.size} hidden"))
    }

    @Test
    fun hiddenItemsRouteExists() {
        assertEquals("settings/hidden", HIDDEN_ITEMS_ROUTE)
    }
}
