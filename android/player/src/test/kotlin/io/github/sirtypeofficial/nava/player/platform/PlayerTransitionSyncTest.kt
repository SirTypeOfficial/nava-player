// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.model.NavaError
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pre-written acceptance test for 0.8.5 item q7 (backlog #7). Agents must not edit.
 *
 * Owner bug: after a song ends, Media3 auto-advances inside its gapless playlist and the notification shows the new
 * song, but the full player, mini player and Home "Continue listening" stay on the old song. The player client must
 * report every media item transition, and the controller must move its queue index to the song that is really playing.
 */
class PlayerTransitionSyncTest {
    private val a = CopyIds.mediaStore("external", 1)
    private val b = CopyIds.mediaStore("external", 2)
    private val c = CopyIds.mediaStore("external", 3)

    @Test
    fun autoAdvanceMovesTheControllerToTheSongThatIsPlaying() {
        val fake = TransitionClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(a, b, c), 0, "Folder", false))
        assertEquals(0, controller.state.value.currentIndex)

        fake.transition(b.value, automatic = true)

        assertEquals(1, controller.state.value.currentIndex)
        assertEquals(b, controller.state.value.queue[controller.state.value.currentIndex].copyId)
        // the next gapless successor is prepared for the new song
        assertEquals(c.value, fake.nextItem?.mediaId)
    }

    @Test
    fun twoAutoAdvancesInARowStayInSync() {
        val fake = TransitionClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(a, b, c), 0, "Folder", false))
        fake.transition(b.value, automatic = true)
        fake.transition(c.value, automatic = true)
        assertEquals(2, controller.state.value.currentIndex)
        assertNull(fake.nextItem?.mediaId)
    }

    @Test
    fun transitionToTheCurrentSongChangesNothing() {
        val fake = TransitionClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(a, b, c), 1, "Folder", false))
        fake.transition(b.value, automatic = false)
        assertEquals(1, controller.state.value.currentIndex)
    }

    @Test
    fun unknownMediaIdIsIgnoredAndNeverCrashes() {
        val fake = TransitionClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(a, b), 0, "Folder", false))
        fake.transition("not-in-queue\u0000\u202e", automatic = true)
        assertEquals(0, controller.state.value.currentIndex)
    }

    @Test
    fun skipFromTheNotificationThenAutoAdvanceStaysInSync() {
        val fake = TransitionClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(a, b, c), 0, "Folder", false))
        controller.next()
        assertEquals(1, controller.state.value.currentIndex)
        // the client echoes the seek it was told to do; this must not move the index again
        fake.transition(b.value, automatic = false)
        assertEquals(1, controller.state.value.currentIndex)
        fake.transition(c.value, automatic = true)
        assertEquals(2, controller.state.value.currentIndex)
    }

    @Test
    fun stateIsPublishedOnEveryTransition() {
        val fake = TransitionClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(a, b, c), 0, "Folder", false))
        val before = controller.state.value
        fake.positionMs = 1_000
        fake.transition(b.value, automatic = true)
        val after = controller.state.value
        assertEquals(1, after.currentIndex)
        assertEquals(1_000, after.positionMs)
        assertEquals(0, before.currentIndex)
    }

    @Test
    fun defaultInterfaceMemberKeepsOlderClientsCompiling() {
        val legacy = object : PlayerClient {
            override val isPlaying: Boolean = false
            override val positionMs: Long = 0
            override val durationMs: Long = 0
            override var error: NavaError? = null
            override var listener: ((PlayerClient) -> Unit)? = null
            override var onEnded: (() -> Unit)? = null
            override fun setTrack(mediaId: String, uri: String, playWhenReady: Boolean) = Unit
            override fun setQueue(items: List<ClientItem>, startIndex: Int, playWhenReady: Boolean, startPositionMs: Long) = Unit
            override fun setNext(item: ClientItem?) = Unit
            override fun addMediaItem(index: Int, item: ClientItem) = Unit
            override fun seekToItem(index: Int, playWhenReady: Boolean) = Unit
            override fun play() = Unit
            override fun pause() = Unit
            override fun seekTo(positionMs: Long) = Unit
            override fun stop() = Unit
            override fun pollPosition(): Long = 0
        }
        legacy.onItemTransition = { _, _ -> }
        assertNull(legacy.onItemTransition)
        AndroidPlayerController(DefaultQueueManager(), legacy)
    }
}

private class TransitionClient : PlayerClient {
    private val items = mutableListOf<ClientItem>()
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

    override fun setTrack(mediaId: String, uri: String, playWhenReady: Boolean) {
        setQueue(listOf(ClientItem(mediaId, uri)), 0, playWhenReady)
    }

    override fun setQueue(items: List<ClientItem>, startIndex: Int, playWhenReady: Boolean, startPositionMs: Long) {
        this.items.clear()
        this.items += items
        nextItem = null
        isPlaying = playWhenReady
        listener?.invoke(this)
    }

    override fun setNext(item: ClientItem?) {
        nextItem = item
    }

    override fun addMediaItem(index: Int, item: ClientItem) {
        items.add(index.coerceIn(0, items.size), item)
    }

    override fun seekToItem(index: Int, playWhenReady: Boolean) {
        isPlaying = playWhenReady
        listener?.invoke(this)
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
