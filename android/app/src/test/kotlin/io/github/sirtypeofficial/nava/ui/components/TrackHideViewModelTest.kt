// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package io.github.sirtypeofficial.nava.ui.components

import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.HIDDEN_KIND_SONG
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.platform.AndroidPlayerController
import io.github.sirtypeofficial.nava.player.platform.ClientItem
import io.github.sirtypeofficial.nava.player.platform.PlayerClient
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.runVmTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import io.github.sirtypeofficial.nava.model.NavaError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackHideViewModelTest {
    @Test
    fun hideThenUndoRestoresTheSong() = runVmTest {
        val library = FakeLibraryRepository()
        val viewModel = TrackHideViewModel(library, FakePlayerController(), StandardTestDispatcher(testScheduler))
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

    @Test
    fun hidingOneSongInALargeLibraryDoesNotRebuildTheQueue() = runVmTest {
        val library = FakeLibraryRepository()
        val release = CompletableDeferred<Unit>()
        library.beforeHideSong = { release.await() }
        val client = CountingClient()
        val controller = AndroidPlayerController(
            DefaultQueueManager(),
            client,
            uriOf = { copyId -> "content://nava/${copyId.value}" },
            metaOf = { null },
        )
        val ids = ArrayList<CopyId>(5_000)
        for (index in 1..5_000) ids.add(CopyId("ms:$index"))
        controller.play(PlayRequest(ids, 0, "Songs", false))
        val replacements = client.replacements
        val viewModel = TrackHideViewModel(library, controller, StandardTestDispatcher(testScheduler))
        try {
            viewModel.hide(copyId = "not-queued", mediaStoreId = 9_001L, label = "Extra")
            assertEquals(HIDDEN_KIND_SONG, viewModel.pending.value?.kind)
            assertTrue(library.hiddenSnapshot().isEmpty())
            assertEquals(replacements, client.replacements)
            assertEquals(0, client.removedIndexes.size)
            assertEquals(5_000, controller.state.value.queue.size)
        } finally {
            release.complete(Unit)
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }
}

private class CountingClient : PlayerClient {
    val removedIndexes = mutableListOf<Int>()
    var replacements = 0
    override var isPlaying: Boolean = false
    override var positionMs: Long = 0
    override var durationMs: Long = 1
    override var error: NavaError? = null
    override var listener: ((PlayerClient) -> Unit)? = null
    override var onEnded: (() -> Unit)? = null

    override fun setTrack(mediaId: String, uri: String, playWhenReady: Boolean) = Unit

    override fun setQueue(items: List<ClientItem>, startIndex: Int, playWhenReady: Boolean, startPositionMs: Long) {
        replacements++
        isPlaying = playWhenReady
    }

    override fun setNext(item: ClientItem?) = Unit
    override fun addMediaItem(index: Int, item: ClientItem) = Unit

    override fun removeMediaItem(index: Int) {
        removedIndexes += index
    }

    override fun seekToItem(index: Int, playWhenReady: Boolean) {
        isPlaying = playWhenReady
    }

    override fun play() {
        isPlaying = true
    }

    override fun pause() {
        isPlaying = false
    }

    override fun seekTo(positionMs: Long) = Unit
    override fun stop() {
        isPlaying = false
    }

    override fun pollPosition(): Long = positionMs
}
