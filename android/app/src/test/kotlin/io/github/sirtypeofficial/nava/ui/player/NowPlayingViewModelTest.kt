// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.player.PlayerState
import io.github.sirtypeofficial.nava.player.QueueEntry
import io.github.sirtypeofficial.nava.player.QueueOrigin
import io.github.sirtypeofficial.nava.player.RepeatMode
import io.github.sirtypeofficial.nava.player.SleepTimer
import io.github.sirtypeofficial.nava.player.SleepTimerMode
import io.github.sirtypeofficial.nava.settings.SleepTimerPreference
import io.github.sirtypeofficial.nava.ui.FakeFavoritesRepository
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.runVmTest
import io.github.sirtypeofficial.nava.ui.sampleRow
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        viewModel.playNextAt(1)
        viewModel.addToQueueAt(1)
        viewModel.playNextAt(9)
        assertEquals(1, player.previousCalls)
        assertEquals(true, player.shuffle)
        assertEquals(1, player.jumped)
        assertEquals(1 to 0, player.moved)
        assertEquals(listOf(CopyId("ms:external:2")), player.playedNext)
        assertEquals(listOf(CopyId("ms:external:2")), player.queued)
    }

    @Test
    fun `heart toggles the playing copy`() = runVmTest {
        val favorites = FakeFavoritesRepository()
        val player = FakePlayerController()
        val viewModel = NowPlayingViewModel(
            repository = FakeLibraryRepository(MutableStateFlow(listOf(sampleRow("ms:1", "Dawn")))),
            player = player,
            favorites = favorites,
            clock = { 1 },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        try {
            player.emit(
                PlayerState(
                    queue = listOf(QueueEntry("e1", CopyId("ms:1"), QueueOrigin.Context)),
                    currentIndex = 0,
                    isPlaying = true,
                    positionMs = 0,
                    durationMs = 1_000,
                    shuffle = false,
                    repeat = RepeatMode.Off,
                    speed = 1f,
                    error = null,
                ),
            )
            advanceUntilIdle()
            assertFalse(viewModel.state.value.favorite)
            viewModel.toggleFavorite()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.favorite)
            assertEquals("ms:1" to FavoriteSource.Local, favorites.toggles.single())
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `position advances while playing and holds while paused`() {
        assertEquals(6_500, displayedPositionMs(4_000, true, 180_000, 1_000, 3_500))
        assertEquals(4_000, displayedPositionMs(4_000, false, 180_000, 1_000, 9_000))
        assertEquals(180_000, displayedPositionMs(179_000, true, 180_000, 0, 5_000))
    }

    @Test
    fun `sleep timer starts extends and cancels`() = runVmTest {
        val sleep = SleepTimer(clock = { 1_000L })
        val settings = FakeSettings()
        val viewModel = NowPlayingViewModel(
            repository = FakeLibraryRepository(),
            player = FakePlayerController(),
            sleep = sleep,
            settings = settings,
            clock = { 1_000L },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        try {
            advanceUntilIdle()
            assertEquals(30, viewModel.state.value.sleepPreference.minutes)
            assertEquals(SleepTimerMode.Off, viewModel.state.value.sleepMode)
            viewModel.startSleepMinutes(0)
            assertEquals(SleepTimerMode.Off, sleep.state.value.mode)
            viewModel.setSleepFade(true)
            viewModel.startSleepMinutes(15)
            advanceUntilIdle()
            assertEquals(SleepTimerMode.Timed, viewModel.state.value.sleepMode)
            assertEquals(1_000L + 15 * 60_000L, viewModel.state.value.sleepDeadlineEpochMs)
            assertTrue(viewModel.state.value.sleepFade)
            assertEquals(SleepTimerPreference(minutes = 15, fade = true), settings.savedSleep.value)
            viewModel.extendSleep()
            advanceUntilIdle()
            assertEquals(1_000L + 20 * 60_000L, viewModel.state.value.sleepDeadlineEpochMs)
            viewModel.cancelSleep()
            advanceUntilIdle()
            assertEquals(SleepTimerMode.Off, viewModel.state.value.sleepMode)
            viewModel.startSleepEndOfTrack()
            advanceUntilIdle()
            assertEquals(SleepTimerMode.EndOfTrack, viewModel.state.value.sleepMode)
            assertEquals(true, settings.savedSleep.value.endOfTrack)
            assertEquals(true, settings.savedSleep.value.fade)
            assertEquals(15, settings.savedSleep.value.minutes)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }
}
