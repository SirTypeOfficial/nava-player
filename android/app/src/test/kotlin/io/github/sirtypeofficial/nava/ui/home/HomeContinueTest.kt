// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.home

import io.github.sirtypeofficial.nava.library.HomeItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeContinueTest {
    @Test
    fun shownOnlyWhenIdleAndTheLastSongStillExists() {
        val song = resume(listOf("a"))
        assertTrue(continueListeningVisible(isPlaying = false, resume = song))
        assertFalse(continueListeningVisible(isPlaying = true, resume = song))
        assertFalse(continueListeningVisible(isPlaying = false, resume = null))
        assertFalse(continueListeningVisible(isPlaying = false, resume = resume(emptyList())))
        assertFalse(continueListeningVisible(isPlaying = false, resume = resume(listOf(""))))
        assertFalse(continueListeningVisible(isPlaying = false, resume = resume(listOf(" "))))
    }

    @Test
    fun theStartIndexMustPointAtARealSong() {
        val shifted = resume(listOf("gone", "kept"), startIndex = 0).copy(copyIds = listOf("", "kept"), startIndex = 0)
        assertFalse(continueListeningVisible(isPlaying = false, resume = shifted))
        val kept = resume(listOf("", "kept"), startIndex = 1)
        assertTrue(continueListeningVisible(isPlaying = false, resume = kept))
    }

    private fun resume(copyIds: List<String>, startIndex: Int = 0) = HomeItem.Resume(
        key = "continue",
        title = "Night",
        subtitle = "Ada",
        copyIds = copyIds,
        startIndex = startIndex,
        mediaStoreAlbumId = 4L,
        mediaStoreId = 9L,
    )
}
