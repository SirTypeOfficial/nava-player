// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import androidx.lifecycle.viewModelScope
import androidx.paging.testing.asSnapshot
import io.github.sirtypeofficial.nava.library.PlaylistRepository
import io.github.sirtypeofficial.nava.library.SmartPlaylistRow
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.runVmTest
import java.lang.reflect.Proxy
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pre-written acceptance test for 0.8.5 item q9b (backlog #9). Agents must not edit.
 * An open Recently played / Most played screen must update by itself when play stats change
 * (the owner plays a song and the list must show it without leaving the screen).
 */
class SmartListLiveRefreshTest {
    @Test
    fun recentlyPlayedReloadsWhenStatsChange() = runVmTest {
        val source = LiveSmartSource()
        source.rows = listOf(liveRow("old"))
        val stats = MutableStateFlow(0)
        val viewModel = PlaylistDetailViewModel(
            playlistId = null,
            smart = SmartList.RecentlyPlayed,
            playlists = unusedPlaylists(),
            queries = source,
            player = FakePlayerController(),
            ioDispatcher = StandardTestDispatcher(testScheduler),
            statsChanges = stats,
        )
        try {
            advanceUntilIdle()
            assertEquals(listOf("old"), viewModel.tracks.asSnapshot().map { it.title })
            source.rows = listOf(liveRow("new"), liveRow("old"))
            stats.value = 1
            advanceUntilIdle()
            assertEquals(listOf("new", "old"), viewModel.tracks.asSnapshot().map { it.title })
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }

    @Test
    fun userPlaylistsIgnoreStatsChanges() = runVmTest {
        val source = LiveSmartSource()
        val stats = MutableStateFlow(0)
        val viewModel = PlaylistDetailViewModel(
            playlistId = null,
            smart = null,
            playlists = unusedPlaylists(),
            queries = source,
            player = FakePlayerController(),
            ioDispatcher = StandardTestDispatcher(testScheduler),
            statsChanges = stats,
        )
        try {
            advanceUntilIdle()
            stats.value = 5
            advanceUntilIdle()
            assertEquals(0, source.calls)
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }
}

private class LiveSmartSource : SmartPlaylistSource {
    var rows: List<SmartPlaylistRow> = emptyList()
    var calls = 0
    override suspend fun rows(list: SmartList): List<SmartPlaylistRow> {
        calls++
        return rows
    }
}

private fun unusedPlaylists(): PlaylistRepository = Proxy.newProxyInstance(
    PlaylistRepository::class.java.classLoader,
    arrayOf(PlaylistRepository::class.java),
) { _, method, _ -> error("not used in this test: ${method.name}") } as PlaylistRepository

private fun liveRow(id: String) = SmartPlaylistRow(
    clusterKey = "c-$id",
    copyId = id,
    title = id,
    addedAtMs = 0,
    sourceKind = "local",
    playCount = 1,
    lastPlayedAtMs = 1,
    favoritedAtMs = null,
)
