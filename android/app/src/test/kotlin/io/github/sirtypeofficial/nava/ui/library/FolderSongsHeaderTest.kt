// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.components.alphabetIndex
import io.github.sirtypeofficial.nava.ui.runVmTest
import io.github.sirtypeofficial.nava.ui.sampleRow
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Test

/** Folder header count, duration, and scroller letters follow the songs actually in the folder. */
class FolderSongsHeaderTest {
    @Test
    fun summaryAndLettersUpdateWhileTheFolderIsOpen() = runVmTest {
        val songs = MutableStateFlow(
            listOf(
                sampleRow("a", "Adele", folder = "Music/Rock"),
                sampleRow("b", "\u0628\u06cc\u062a\u0644\u0632", folder = "Music/Rock").copy(isPreferred = false),
                sampleRow("c", "Other", folder = "Music/Jazz"),
            ),
        )
        val settings = FakeSettings(true)
        val viewModel = FolderSongsViewModel("Music/Rock", FakeLibraryRepository(songs), FakePlayerController(), settings)
        try {
            advanceUntilIdle()
            val hidden = viewModel.summary.value
            assertEquals(1, hidden?.songCount)
            assertEquals(180_000L, hidden?.totalDurationMs)
            assertEquals(listOf("Adele"), viewModel.labels.value)

            settings.setHideDuplicates(false)
            advanceUntilIdle()
            assertEquals(2, viewModel.summary.value?.songCount)
            assertEquals(360_000L, viewModel.summary.value?.totalDurationMs)
            assertEquals(listOf("A", "\u0628"), alphabetIndex(viewModel.labels.value).map { it.letter })

            songs.value = songs.value + sampleRow("d", "Cold", folder = "Music/Rock")
            advanceUntilIdle()
            assertEquals(3, viewModel.summary.value?.songCount)
            assertEquals(listOf("A", "C", "\u0628"), alphabetIndex(viewModel.labels.value).map { it.letter })
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }
}
