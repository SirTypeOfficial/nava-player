// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.telegram

import io.github.sirtypeofficial.nava.library.ChatSyncStatus
import io.github.sirtypeofficial.nava.telegram.TelegramChat
import io.github.sirtypeofficial.nava.telegram.TelegramChatKind
import io.github.sirtypeofficial.nava.ui.runVmTest
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelegramSourcesViewModelTest {
    @Test
    fun togglePersistsTheChatAndSyncs() = runVmTest {
        val selected = mutableSetOf<Long>()
        var syncs = 0
        val viewModel = TelegramSourcesViewModel(
            loadChats = {
                listOf(
                    TelegramChat(4, "Jazz", TelegramChatKind.Channel),
                    TelegramChat(5, "Ada", TelegramChatKind.Private),
                )
            },
            readSelected = { selected.toSet() },
            writeSelected = { ids ->
                selected.clear()
                selected += ids
            },
            syncTracks = {
                syncs++
                emptyList()
            },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        viewModel.refresh()
        advanceUntilIdle()
        assertFalse(viewModel.state.value.loading)
        assertEquals(TelegramChatKind.Channel, viewModel.state.value.rows.single { it.id == 4L }.kind)
        assertFalse(viewModel.state.value.rows.single { it.id == 4L }.selected)
        assertEquals(1, syncs)

        viewModel.toggle(4, true)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.rows.single { it.id == 4L }.selected)
        assertEquals(setOf(4L), selected)
        assertEquals(2, syncs)

        viewModel.toggle(4, false)
        advanceUntilIdle()
        assertFalse(viewModel.state.value.rows.single { it.id == 4L }.selected)
        assertTrue(selected.isEmpty())
        assertEquals(3, syncs)
    }

    @Test
    fun filtersByTitleAndShowsRetryWhenLoadFails() = runVmTest {
        var fail = true
        var syncs = 0
        val viewModel = TelegramSourcesViewModel(
            loadChats = {
                if (fail) error("offline")
                listOf(
                    TelegramChat(4, "Jazz", TelegramChatKind.Channel),
                    TelegramChat(5, "Ada", TelegramChatKind.Private),
                )
            },
            readSelected = { emptySet() },
            writeSelected = {},
            syncTracks = {
                syncs++
                emptyList()
            },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        viewModel.refresh()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.error)
        assertFalse(viewModel.state.value.loading)
        assertEquals(0, syncs)

        fail = false
        viewModel.refresh()
        advanceUntilIdle()
        assertFalse(viewModel.state.value.error)
        viewModel.setQuery("ada")
        assertEquals(listOf(5L), viewModel.state.value.rows.matchingTitle(viewModel.state.value.query).map { it.id })
        assertEquals(1, syncs)
    }

    @Test
    fun selectedChatShowsSyncErrorThenSyncedCount() = runVmTest {
        var fail = true
        val viewModel = TelegramSourcesViewModel(
            loadChats = { listOf(TelegramChat(4, "Jazz", TelegramChatKind.Channel)) },
            readSelected = { setOf(4L) },
            writeSelected = {},
            syncTracks = {
                if (fail) listOf(ChatSyncStatus(4L, songs = 0, failed = true))
                else listOf(ChatSyncStatus(4L, songs = 3, failed = false))
            },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(TelegramSourceSync.Error, viewModel.state.value.rows.single().sync)

        fail = false
        viewModel.retry(4L)
        advanceUntilIdle()
        val row = viewModel.state.value.rows.single()
        assertEquals(TelegramSourceSync.Synced, row.sync)
        assertEquals(3, row.songCount)
    }
}
