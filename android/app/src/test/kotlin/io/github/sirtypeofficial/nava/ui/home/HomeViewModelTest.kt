// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.home

import io.github.sirtypeofficial.nava.library.Greeting
import io.github.sirtypeofficial.nava.library.HomeItem
import io.github.sirtypeofficial.nava.library.HomeModel
import io.github.sirtypeofficial.nava.library.HomeRepository
import io.github.sirtypeofficial.nava.library.HomeShelf
import io.github.sirtypeofficial.nava.library.HomeShelfKind
import io.github.sirtypeofficial.nava.library.LibrarySummary
import io.github.sirtypeofficial.nava.library.UserPlaylist
import io.github.sirtypeofficial.nava.local.ScanProgress
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.ui.FakePermissions
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.FakeScanner
import io.github.sirtypeofficial.nava.ui.runVmTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @Test
    fun `publishes the snapshot and plays a shelf or mix`() = runVmTest {
        val home = FakeHome(
            HomeModel(
                greeting = Greeting.Evening,
                shelves = listOf(
                    HomeShelf(
                        kind = HomeShelfKind.RecentlyPlayed,
                        key = "recently-played",
                        items = listOf(track("a"), track("b")),
                    ),
                    HomeShelf(
                        kind = HomeShelfKind.Mixes,
                        key = "for-you",
                        items = listOf(
                            HomeItem.Mix(
                                key = "mix:id:ada",
                                artistId = "ada",
                                artistName = "Ada",
                                copyIds = listOf("a", "b"),
                                mediaStoreAlbumId = null,
                            ),
                        ),
                    ),
                ),
                accentAlbumId = 4L,
            ),
        )
        val player = FakePlayerController()
        val scanner = FakeScanner()
        val viewModel = homeVm(home, player, scanner, granted = true)
        advanceUntilIdle()
        assertEquals(Greeting.Evening, viewModel.state.value.greeting)
        assertEquals(4L, viewModel.state.value.accentAlbumId)
        assertEquals(listOf(210), home.offsets)
        assertEquals(listOf(SyncReason.ColdStart), scanner.reasons)
        assertFalse(viewModel.state.value.empty)
        viewModel.playTrack("recently-played", "b")
        assertEquals(listOf(CopyId("a"), CopyId("b")), player.plays.single().copyIds)
        assertEquals(1, player.plays.single().startIndex)
        viewModel.playMix("mix:id:ada")
        assertEquals(0, player.plays.last().startIndex)
        assertEquals(listOf(CopyId("a"), CopyId("b")), player.plays.last().copyIds)
    }

    @Test
    fun `empty snapshot stays empty and a failure can be retried`() = runVmTest {
        val home = FakeHome(HomeModel(Greeting.Morning, emptyList(), null))
        val viewModel = homeVm(home, FakePlayerController(), FakeScanner(), granted = false)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.empty)
        assertTrue(viewModel.state.value.shelves.isEmpty())
        home.failure = IllegalStateException("down")
        viewModel.refresh()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.failed)
        assertFalse(viewModel.state.value.empty)
    }

    @Test
    fun `scan asks for access until it is granted`() = runVmTest {
        val home = FakeHome(HomeModel(Greeting.Night, emptyList(), null))
        val scanner = FakeScanner()
        val permissions = FakePermissions(false)
        val viewModel = homeVm(home, FakePlayerController(), scanner, granted = false, permissions = permissions)
        advanceUntilIdle()
        viewModel.scan()
        assertTrue(viewModel.state.value.needsPermission)
        assertTrue(scanner.reasons.isEmpty())
        viewModel.onPermissionResult(false)
        assertTrue(viewModel.state.value.needsPermission)
        assertTrue(scanner.reasons.isEmpty())
        permissions.granted = true
        viewModel.onPermissionResult(true)
        advanceUntilIdle()
        assertEquals(listOf(SyncReason.AfterPermission), scanner.reasons)
        assertFalse(viewModel.state.value.needsPermission)
    }

    @Test
    fun `resume after a settings grant scans`() = runVmTest {
        val scanner = FakeScanner()
        val permissions = FakePermissions(false)
        val viewModel = homeVm(
            FakeHome(HomeModel(Greeting.Morning, emptyList(), null)),
            FakePlayerController(),
            scanner,
            granted = false,
            permissions = permissions,
        )
        advanceUntilIdle()
        assertTrue(viewModel.state.value.needsPermission)
        assertTrue(scanner.reasons.isEmpty())
        permissions.granted = true
        viewModel.onResume()
        advanceUntilIdle()
        assertEquals(listOf(SyncReason.AfterPermission), scanner.reasons)
        assertFalse(viewModel.state.value.needsPermission)
    }

    @Test
    fun `plays songs already found while the scan is still running`() = runVmTest {
        val home = FakeHome(
            HomeModel(
                greeting = Greeting.Night,
                shelves = listOf(
                    HomeShelf(
                        kind = HomeShelfKind.RecentlyAdded,
                        key = "recently-added",
                        items = listOf(track("a"), track("b")),
                    ),
                ),
                accentAlbumId = null,
            ),
        )
        val player = FakePlayerController()
        val scanner = FakeScanner()
        scanner.progress.value = ScanProgress.Scanning(phase = 1, done = 450, total = 5036)
        val viewModel = homeVm(home, player, scanner, granted = true)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.scanning)
        assertEquals(450, viewModel.state.value.scannedSongs)
        assertFalse(viewModel.state.value.empty)
        viewModel.playTrack("recently-added", "a")
        val queued = player.plays.single()
        assertEquals(listOf(CopyId("a"), CopyId("b")), queued.copyIds)
        assertEquals(0, queued.startIndex)
    }

    @Test
    fun `first load reports library ready once`() = runVmTest {
        var reports = 0
        val viewModel = homeVm(
            FakeHome(HomeModel(Greeting.Night, emptyList(), null)),
            FakePlayerController(),
            FakeScanner(),
            granted = true,
            onLibraryReady = { reports++ },
        )
        advanceUntilIdle()
        assertEquals(1, reports)
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(1, reports)
    }

    @Test
    fun `playback flag follows the player without rebuilding shelves`() = runVmTest {
        val player = FakePlayerController()
        val viewModel = homeVm(
            FakeHome(HomeModel(Greeting.Night, emptyList(), null)),
            player,
            FakeScanner(),
            granted = true,
        )
        advanceUntilIdle()
        assertFalse(viewModel.state.value.playing)
        player.emit(player.state.value.copy(isPlaying = true))
        advanceUntilIdle()
        assertTrue(viewModel.state.value.playing)
        player.emit(player.state.value.copy(isPlaying = false))
        advanceUntilIdle()
        assertFalse(viewModel.state.value.playing)
    }
}

private fun track(id: String) = HomeItem.Track(
    key = "track:$id",
    copyId = id,
    clusterKey = id,
    title = id,
    subtitle = "Ada",
    mediaStoreAlbumId = null,
    telegram = false,
)

private fun TestScope.homeVm(
    home: FakeHome,
    player: FakePlayerController,
    scanner: FakeScanner,
    granted: Boolean,
    permissions: FakePermissions = FakePermissions(granted),
    onLibraryReady: () -> Unit = {},
) = HomeViewModel(
    home = home,
    librarySignals = MutableStateFlow(LibrarySummary(0, 0, 0, 0, 0)),
    playlistSignals = MutableStateFlow<List<UserPlaylist>>(emptyList()),
    favoriteSignals = MutableStateFlow(emptySet()),
    player = player,
    scanner = scanner,
    permissions = permissions,
    ioDispatcher = StandardTestDispatcher(testScheduler),
    clock = { 0L },
    zoneOffsetMinutes = { 210 },
    onLibraryReady = onLibraryReady,
)

private class FakeHome(var model: HomeModel) : HomeRepository {
    val offsets = mutableListOf<Int>()
    var failure: Exception? = null

    override suspend fun load(zoneOffsetMinutes: Int, hideDuplicates: Boolean): HomeModel {
        offsets += zoneOffsetMinutes
        failure?.let { throw it }
        return model
    }
}
