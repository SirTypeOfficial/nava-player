// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakePermissions
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.FakeScanner
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.runVmTest
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.settings.SongSortField
import io.github.sirtypeofficial.nava.ui.sampleRow
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryViewModelTest {
    @Test
    fun `shows songs and plays the tapped index`() = runVmTest {
        val songs = MutableStateFlow(listOf(sampleRow("ms:1", "One"), sampleRow("ms:2", "Two")))
        val player = FakePlayerController()
        val scanner = FakeScanner()
        val viewModel = LibraryViewModel(FakeLibraryRepository(songs), player, FakePermissions(true), scanner, FakeSettings())
        advanceUntilIdle()
        assertEquals(listOf("One", "Two"), viewModel.songs.asSnapshot().map { it.copy.title })
        assertEquals(listOf(SyncReason.ColdStart), scanner.reasons)
        viewModel.play("ms:2")
        advanceUntilIdle()
        val request = player.plays.single()
        assertEquals(1, request.startIndex)
        assertEquals(listOf(CopyId("ms:1"), CopyId("ms:2")), request.copyIds)
        assertEquals(false, request.shuffle)
        viewModel.selectTab(LibraryTab.Artists)
        assertEquals(LibraryTab.Artists, viewModel.state.value.tab)
    }

    @Test
    fun `scans after audio permission is granted`() = runVmTest {
        val scanner = FakeScanner()
        val permissions = FakePermissions(false)
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(),
            FakePlayerController(),
            permissions,
            scanner,
            FakeSettings(),
        )
        advanceUntilIdle()
        assertEquals(AccessState.NeedsPermission, viewModel.state.value.access)
        assertTrue(scanner.reasons.isEmpty())
        permissions.granted = true
        viewModel.onPermissionResult(true)
        advanceUntilIdle()
        assertEquals(AccessState.Ready, viewModel.state.value.access)
        assertEquals(listOf(SyncReason.AfterPermission), scanner.reasons)
        viewModel.onPermissionResult(true)
        advanceUntilIdle()
        assertEquals(1, scanner.reasons.size)
    }

    @Test
    fun `hide duplicates keeps preferred songs`() = runVmTest {
        val songs = MutableStateFlow(
            listOf(
                sampleRow("a", "A").copy(isPreferred = true),
                sampleRow("b", "B").copy(isPreferred = false),
            ),
        )
        val settings = FakeSettings(false)
        val player = FakePlayerController()
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(songs),
            player,
            FakePermissions(true),
            FakeScanner(),
            settings,
        )
        advanceUntilIdle()
        assertEquals(listOf("A", "B"), viewModel.songs.asSnapshot().map { it.copy.title })
        settings.setHideDuplicates(true)
        advanceUntilIdle()
        assertEquals(listOf("A"), viewModel.songs.asSnapshot().map { it.copy.title })
        viewModel.playAll(shuffle = false)
        advanceUntilIdle()
        assertEquals(listOf(CopyId("a")), player.plays.single().copyIds)
    }

    @Test
    fun `sorts by file name and queues the same album`() = runVmTest {
        val ten = sampleRow("ms:10", "Ten").copy(locatorSummary = "Music/track10.mp3")
        val two = sampleRow("ms:2", "Two").copy(locatorSummary = "Music/track2.mp3")
        val songs = MutableStateFlow(listOf(ten, two))
        val settings = FakeSettings()
        val player = FakePlayerController()
        val viewModel = LibraryViewModel(FakeLibraryRepository(songs), player, FakePermissions(true), FakeScanner(), settings)
        advanceUntilIdle()
        settings.setSongSort(SongSort(SongSortField.FileName, descending = false))
        advanceUntilIdle()
        assertEquals(listOf("Two", "Ten"), viewModel.songs.asSnapshot().map { it.copy.title })
        val albumA = sampleRow("ms:a", "A").let { row -> row.copy(copy = row.copy.copy(album = "Same")) }
        val albumB = sampleRow("ms:b", "B").let { row -> row.copy(copy = row.copy.copy(album = "Other")) }
        songs.value = listOf(albumB, albumA)
        settings.setNextUpRule(NextUpRule.SameAlbum.storageKey())
        advanceUntilIdle()
        viewModel.play("ms:a")
        advanceUntilIdle()
        assertEquals(listOf(CopyId("ms:a")), player.plays.single().copyIds)
        viewModel.playNext("ms:a")
        viewModel.addToQueue("ms:a")
        advanceUntilIdle()
        assertEquals(CopyId("ms:a"), player.playedNext.single())
        assertEquals(CopyId("ms:a"), player.queued.single())
    }

    @Test
    fun `play all and shuffle use every matching id`() = runVmTest {
        val songs = MutableStateFlow(listOf(sampleRow("a", "A"), sampleRow("b", "B"), sampleRow("c", "C")))
        val player = FakePlayerController()
        val viewModel = LibraryViewModel(FakeLibraryRepository(songs), player, FakePermissions(true), FakeScanner(), FakeSettings())
        advanceUntilIdle()
        viewModel.playAll(shuffle = false)
        advanceUntilIdle()
        assertEquals(listOf(CopyId("a"), CopyId("b"), CopyId("c")), player.plays.single().copyIds)
        assertFalse(player.plays.single().shuffle)
        viewModel.playAll(shuffle = true)
        advanceUntilIdle()
        assertEquals(3, player.plays.last().copyIds.size)
        assertTrue(player.plays.last().shuffle)
    }

    @Test
    fun `a failed scan shows an error and retry scans again`() = runVmTest {
        val scanner = FakeScanner()
        scanner.failure = IllegalStateException("provider")
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(),
            FakePlayerController(),
            FakePermissions(true),
            scanner,
            FakeSettings(),
        )
        advanceUntilIdle()
        assertTrue(viewModel.state.value.scanFailed)
        scanner.failure = null
        viewModel.retryScan()
        advanceUntilIdle()
        assertFalse(viewModel.state.value.scanFailed)
        assertEquals(listOf(SyncReason.ColdStart, SyncReason.UserRefresh), scanner.reasons)
    }
}
