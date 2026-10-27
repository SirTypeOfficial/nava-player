// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.player.PlayerState
import io.github.sirtypeofficial.nava.player.QueueEntry
import io.github.sirtypeofficial.nava.player.QueueOrigin
import io.github.sirtypeofficial.nava.player.RepeatMode
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.runVmTest
import io.github.sirtypeofficial.nava.ui.sampleRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingViewModelTest {
    @Test
    fun `maps the current song and queue actions`() = runVmTest {
        val repository = FakeLibraryRepository(
            MutableStateFlow(listOf(sampleRow("ms:external:1", "Dawn", "Mira"))),
        )
        val player = FakePlayerController()
        val viewModel = NowPlayingViewModel(repository, player, clock = { 5_000 })
        player.emit(
            PlayerState(
                queue = listOf(
                    QueueEntry("e1", CopyId("ms:external:1"), QueueOrigin.Context),
                    QueueEntry("e2", CopyId("ms:external:2"), QueueOrigin.UserQueue),
                ),
                currentIndex = 0,
                isPlaying = true,
                positionMs = 4_000,
                durationMs = 180_000,
                shuffle = false,
                repeat = RepeatMode.Off,
                speed = 1f,
                error = null,
            ),
        )
        advanceUntilIdle()
        val state = viewModel.state.value
        assertEquals("Dawn", state.title)
        assertEquals("Mira", state.artist)
        assertTrue(state.isPlaying)
        assertTrue(state.hasTrack)
        assertEquals(4_000, state.positionMs)
        assertEquals(5_000, state.sampledAtMs)
        assertTrue(state.queue[1].userQueued)
        viewModel.previous()
        viewModel.setShuffle(true)
        viewModel.jumpTo(1)
        viewModel.move(1, 0)
        assertEquals(1, player.previousCalls)
        assertEquals(true, player.shuffle)
        assertEquals(1, player.jumped)
        assertEquals(1 to 0, player.moved)
    }

    @Test
    fun `position advances while playing and holds while paused`() {
        assertEquals(6_500, displayedPositionMs(4_000, true, 180_000, 1_000, 3_500))
        assertEquals(4_000, displayedPositionMs(4_000, false, 180_000, 1_000, 9_000))
        assertEquals(180_000, displayedPositionMs(179_000, true, 180_000, 0, 5_000))
    }
}
