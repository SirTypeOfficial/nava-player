// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.model.NavaDiagnostics
import io.github.sirtypeofficial.nava.model.NavaError
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

/** Coded player diagnostics must not include a media id or a title. */
class TargetedDiagnosticsTest {
    private val seen = mutableListOf<String>()

    @Before
    fun setUp() {
        seen.clear()
        NavaDiagnostics.sink = { level, code, message -> seen += "$level $code $message" }
    }

    @After
    fun tearDown() {
        NavaDiagnostics.sink = null
    }

    @Test
    fun unknownQueueItemLogsPlr01WithoutTheMediaId() {
        val fake = RecordingClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        val first = CopyIds.mediaStore("external", 1)
        val second = CopyIds.mediaStore("external", 2)
        controller.play(PlayRequest(listOf(first, second), 0, "Folder", false))
        fake.transition("secret-media-id", automatic = true)
        assertEquals(listOf("W PLR01 player moved to an item not in the queue (size 2)"), seen)
        assertFalse(seen.single().contains("secret-media-id"))
    }

    @Test
    fun missingUriLogsPlr03WithoutATitle() {
        val controller = AndroidPlayerController(
            DefaultQueueManager(),
            RecordingClient(),
            uriOf = { null },
        )
        controller.play(PlayRequest(listOf(CopyIds.mediaStore("external", 9)), 0, "Folder", false))
        assertEquals(listOf("E PLR03 song has no playable uri"), seen)
        assertFalse(seen.single().contains("ms:"))
    }
}

private class RecordingClient : PlayerClient {
    override var isPlaying: Boolean = false
    override var positionMs: Long = 0
    override var durationMs: Long = 180_000
    override var error: NavaError? = null
    override var listener: ((PlayerClient) -> Unit)? = null
    override var onEnded: (() -> Unit)? = null
    override var onItemTransition: ((String, Boolean) -> Unit)? = null

    fun transition(mediaId: String, automatic: Boolean) {
        onItemTransition?.invoke(mediaId, automatic)
    }

    override fun setTrack(mediaId: String, uri: String, playWhenReady: Boolean) = Unit

    override fun setQueue(items: List<ClientItem>, startIndex: Int, playWhenReady: Boolean, startPositionMs: Long) {
        isPlaying = playWhenReady
        listener?.invoke(this)
    }

    override fun setNext(item: ClientItem?) = Unit
    override fun addMediaItem(index: Int, item: ClientItem) = Unit
    override fun seekToItem(index: Int, playWhenReady: Boolean) = Unit
    override fun play() {
        isPlaying = true
    }

    override fun pause() {
        isPlaying = false
    }

    override fun seekTo(positionMs: Long) {
        this.positionMs = positionMs
    }

    override fun stop() {
        isPlaying = false
    }

    override fun pollPosition(): Long = positionMs
}
