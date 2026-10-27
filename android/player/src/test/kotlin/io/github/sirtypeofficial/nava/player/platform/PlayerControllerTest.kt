// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.model.NavaError
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerControllerTest {
    @Test
    fun playReachesIsPlaying() {
        val fake = FakePlayerClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        val id = CopyIds.mediaStore("external", 7)
        controller.play(PlayRequest(listOf(id), 0, "Songs", false))
        assertTrue(controller.state.value.isPlaying)
        assertEquals(0, controller.state.value.currentIndex)
        assertEquals("content://media/external/audio/media/7", fake.uri)
        assertEquals(id.value, fake.mediaId)
    }

    @Test
    fun pauseClearsIsPlaying() {
        val fake = FakePlayerClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(CopyId("ms:external:1")), 0, null, false))
        controller.pause()
        assertFalse(controller.state.value.isPlaying)
    }

    @Test
    fun previousInsideTheRestartWindowSeeksToZero() {
        val fake = FakePlayerClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(CopyId("ms:external:1"), CopyId("ms:external:2")), 1, null, false))
        fake.positionMs = 4_000
        controller.previous()
        assertEquals(0L, fake.positionMs)
        assertEquals(1, controller.state.value.currentIndex)
    }

    @Test
    fun trackEndAdvancesWhenRepeatIsOff() {
        val fake = FakePlayerClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(CopyId("ms:external:1"), CopyId("ms:external:2")), 0, null, false))
        fake.complete()
        assertEquals(1, controller.state.value.currentIndex)
        assertEquals("ms:external:2", fake.mediaId)
        assertTrue(controller.state.value.isPlaying)
    }
}

private class FakePlayerClient : PlayerClient {
    var mediaId: String? = null
    var uri: String? = null
    override var isPlaying: Boolean = false
    override var positionMs: Long = 0
    override var durationMs: Long = 180_000
    override var error: NavaError? = null
    override var listener: ((PlayerClient) -> Unit)? = null
    override var onEnded: (() -> Unit)? = null

    override fun setTrack(mediaId: String, uri: String, playWhenReady: Boolean) {
        this.mediaId = mediaId
        this.uri = uri
        positionMs = 0
        isPlaying = playWhenReady
        listener?.invoke(this)
    }

    override fun play() {
        isPlaying = true
        listener?.invoke(this)
    }

    override fun pause() {
        isPlaying = false
        listener?.invoke(this)
    }

    override fun seekTo(positionMs: Long) {
        this.positionMs = positionMs
        listener?.invoke(this)
    }

    override fun stop() {
        isPlaying = false
        mediaId = null
        uri = null
        listener?.invoke(this)
    }

    fun complete() {
        isPlaying = false
        onEnded?.invoke()
    }
}
