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
import io.github.sirtypeofficial.nava.ui.sampleRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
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
        assertEquals(listOf("One", "Two"), viewModel.state.value.songs.map { it.copy.title })
        assertEquals(listOf(SyncReason.ColdStart), scanner.reasons)
        viewModel.playAt(1)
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
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(songs),
            FakePlayerController(),
            FakePermissions(true),
            FakeScanner(),
            settings,
        )
        advanceUntilIdle()
        assertEquals(listOf("A", "B"), viewModel.state.value.songs.map { it.copy.title })
        settings.setHideDuplicates(true)
        advanceUntilIdle()
        assertEquals(listOf("A"), viewModel.state.value.songs.map { it.copy.title })
    }
}
