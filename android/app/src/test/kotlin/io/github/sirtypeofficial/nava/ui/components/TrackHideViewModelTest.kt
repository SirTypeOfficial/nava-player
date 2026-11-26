// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package io.github.sirtypeofficial.nava.ui.components

import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.HIDDEN_KIND_SONG
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.runVmTest
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackHideViewModelTest {
    @Test
    fun hideThenUndoRestoresTheSong() = runVmTest {
        val library = FakeLibraryRepository()
        val viewModel = TrackHideViewModel(library, StandardTestDispatcher(testScheduler))
        try {
            viewModel.hide(copyId = "copy", mediaStoreId = 5L, label = "One")
            assertEquals(HIDDEN_KIND_SONG, viewModel.pending.value?.kind)
            assertEquals("ms:5", viewModel.pending.value?.key)
            assertTrue(library.hiddenSnapshot().isEmpty())
            advanceUntilIdle()
            assertEquals(listOf("ms:5"), library.hiddenSnapshot().map { it.key })
            assertEquals(HIDDEN_KIND_SONG, viewModel.pending.value?.kind)
            viewModel.undo()
            advanceUntilIdle()
            assertTrue(library.hiddenSnapshot().isEmpty())
            assertNull(viewModel.pending.value)
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }
}
