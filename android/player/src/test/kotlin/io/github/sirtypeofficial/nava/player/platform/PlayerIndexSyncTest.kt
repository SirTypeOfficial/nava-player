// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.model.NavaError
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.SleepTimer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Index sync for AUTO (song ended) and SEEK (notification, Bluetooth, Android Auto).
 * A transition must not advance the queue a second time.
 */
class PlayerIndexSyncTest {
    private val a = CopyIds.mediaStore("external", 1)
    private val b = CopyIds.mediaStore("external", 2)
    private val c = CopyIds.mediaStore("external", 3)

    @Test
    fun autoReasonMovesToTheNextSongAndKeepsPlaying() {
        val fake = SyncClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(a, b, c), 0, "Folder", false))
        fake.transition(b.value, automatic = true)
        assertEquals(1, controller.state.value.currentIndex)
        assertEquals(b, controller.state.value.queue[1].copyId)
        assertTrue(fake.isPlaying)
        assertEquals(c.value, fake.nextItem?.mediaId)
    }

    @Test
    fun seekReasonJumpsToTheChosenSongWithoutPausing() {
        val fake = SyncClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(a, b, c), 0, "Folder", false))
        fake.transition(c.value, automatic = false)
        assertEquals(2, controller.state.value.currentIndex)
        assertEquals(c, controller.state.value.queue[2].copyId)
        assertTrue(fake.isPlaying)
    }

    @Test
    fun automaticEndOfTrackSleepPausesOnTheNewSong() {
        val fake = SyncClient()
        val sleep = SleepTimer(clock = { 0L })
        val controller = AndroidPlayerController(DefaultQueueManager(), fake, sleep)
        controller.play(PlayRequest(listOf(a, b), 0, "Folder", false))
        sleep.startEndOfTrack(fade = false)
        fake.transition(b.value, automatic = true)
        assertEquals(1, controller.state.value.currentIndex)
        assertFalse(fake.isPlaying)
    }

    @Test
    fun echoingTheCurrentIndexDoesNotMoveAgain() {
        val fake = SyncClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(a, b, c), 0, "Folder", false))
        controller.next()
        val index = controller.state.value.currentIndex
        fake.transition(b.value, automatic = false)
        assertEquals(index, controller.state.value.currentIndex)
    }
}

private class SyncClient : PlayerClient {
    override var isPlaying: Boolean = false
    override var positionMs: Long = 0
    override var durationMs: Long = 180_000
    override var error: NavaError? = null
    override var listener: ((PlayerClient) -> Unit)? = null
    override var onEnded: (() -> Unit)? = null
    override var onItemTransition: ((String, Boolean) -> Unit)? = null
    var nextItem: ClientItem? = null

    fun transition(mediaId: String, automatic: Boolean) {
        onItemTransition?.invoke(mediaId, automatic)
    }

    override fun setTrack(mediaId: String, uri: String, playWhenReady: Boolean) = Unit

    override fun setQueue(items: List<ClientItem>, startIndex: Int, playWhenReady: Boolean, startPositionMs: Long) {
        nextItem = null
        isPlaying = playWhenReady
    }

    override fun setNext(item: ClientItem?) {
        nextItem = item
    }

    override fun addMediaItem(index: Int, item: ClientItem) = Unit

    override fun seekToItem(index: Int, playWhenReady: Boolean) {
        isPlaying = playWhenReady
    }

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
