// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.model.NavaError
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.SleepTimer
import io.github.sirtypeofficial.nava.player.SleepTimerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerControllerTest {
    @Test
    fun playCopiesMetadataOntoTheQueueItem() {
        val fake = FakePlayerClient()
        val id = CopyIds.mediaStore("external", 7)
        val controller = AndroidPlayerController(
            DefaultQueueManager(),
            fake,
            metaOf = {
                PlaybackMetadata(
                    title = "Tone A",
                    artist = "Ada",
                    albumTitle = "Ones",
                    albumArtist = "Ada",
                    durationMs = 180_000,
                    artworkUri = "content://media/external/audio/albumart/3",
                )
            },
        )
        controller.play(PlayRequest(listOf(id), 0, "Songs", false))
        val item = fake.items.single()
        assertEquals("Tone A", item.title)
        assertEquals("Ada", item.artist)
        assertEquals("Ones", item.albumTitle)
        assertEquals("content://media/external/audio/albumart/3", item.artworkUri)
        assertNotEquals(id.value, item.title)
    }

    @Test
    fun gaplessSetNextRespectsAutoplayAndStopAtEnd() {
        val fake = FakePlayerClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        val first = CopyIds.mediaStore("external", 1)
        val second = CopyIds.mediaStore("external", 2)
        controller.play(PlayRequest(listOf(first, second), 0, "Album", false))
        assertEquals(second.value, fake.nextItem?.mediaId)
        controller.setStopAtEnd(true)
        assertEquals(second.value, fake.nextItem?.mediaId)
        controller.jumpTo(1)
        assertEquals(null, fake.nextItem?.mediaId)
        controller.setStopAtEnd(false)
        assertEquals(null, fake.nextItem?.mediaId)
        controller.cycleRepeat()
        assertEquals(first.value, fake.nextItem?.mediaId)
        controller.setStopAtEnd(true)
        assertEquals(null, fake.nextItem?.mediaId)
    }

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

    @Test
    fun endOfTrackSleepPausesInsteadOfRepeating() {
        val fake = FakePlayerClient()
        val sleep = SleepTimer(clock = { 0L })
        val controller = AndroidPlayerController(DefaultQueueManager(), fake, sleep = sleep)
        controller.play(PlayRequest(listOf(CopyId("ms:external:1")), 0, null, false))
        controller.cycleRepeat()
        controller.cycleRepeat()
        sleep.startEndOfTrack(fade = false)
        fake.complete()
        assertFalse(controller.state.value.isPlaying)
        assertEquals(0, controller.state.value.currentIndex)
        assertEquals(SleepTimerMode.Off, sleep.state.value.mode)
    }

    @Test
    fun playNextInsertsAfterCurrentAndAddUsesTheQueueIndex() {
        val fake = FakePlayerClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(CopyId("ms:external:1"), CopyId("ms:external:2")), 0, null, false))
        controller.playNext(CopyId("ms:external:3"))
        assertEquals(1, fake.inserts.single().first)
        controller.addToQueue(CopyId("ms:external:4"))
        assertEquals(2, fake.inserts.last().first)
        assertEquals(4, fake.items.size)
    }

    @Test
    fun restoreStaysPausedAtTheSavedPosition() {
        val fake = FakePlayerClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.restorePaused(listOf(CopyId("ms:external:1"), CopyId("ms:external:2")), 1, 12_000)
        assertFalse(controller.state.value.isPlaying)
        assertEquals(1, controller.state.value.currentIndex)
        assertEquals(12_000L, controller.state.value.positionMs)
        assertEquals(listOf("ms:external:1", "ms:external:2"), fake.items.map { it.mediaId })
    }

    @Test
    fun shizukuTracksAreSkippedWhenTheBinderIsDown() {
        val fake = FakePlayerClient()
        val local = CopyId("local-song")
        val blockedId = CopyId("shizuku-song")
        val shizukuUri = "content://io.github.sirtypeofficial.nava.telegram.audio/file?path=%2Fsong"
        val controller = AndroidPlayerController(
            DefaultQueueManager(),
            fake,
            uriOf = { id ->
                if (id == blockedId) shizukuUri else "content://media/external/audio/media/1"
            },
            blocked = { uri -> uri.contains("telegram.audio") },
        )
        controller.play(PlayRequest(listOf(local, blockedId), 0, null, false))
        assertEquals(listOf(local.value), fake.items.map { it.mediaId })
        assertEquals(listOf(local.value), controller.state.value.queue.map { it.copyId.value })
    }

    @Test
    fun aQueueOfOnlyShizukuTracksPausesWithTheStartMessage() {
        val fake = FakePlayerClient()
        val blockedId = CopyId("shizuku-song")
        val controller = AndroidPlayerController(
            DefaultQueueManager(),
            fake,
            uriOf = { "content://io.github.sirtypeofficial.nava.telegram.audio/file?path=%2Fsong" },
            blocked = { true },
        )
        controller.play(PlayRequest(listOf(blockedId), 0, null, false))
        assertEquals(NavaError.Playback.ShizukuStopped, fake.error)
        assertEquals(NavaError.Playback.ShizukuStopped, controller.state.value.error)
        assertFalse(controller.state.value.isPlaying)
        assertTrue(controller.state.value.queue.isEmpty())
    }
}

private class FakePlayerClient : PlayerClient {
    val items = mutableListOf<ClientItem>()
    val inserts = mutableListOf<Pair<Int, ClientItem>>()
    var mediaId: String? = null
    var uri: String? = null
    override var isPlaying: Boolean = false
    override var positionMs: Long = 0
    override var durationMs: Long = 180_000
    override var error: NavaError? = null
    override var listener: ((PlayerClient) -> Unit)? = null
    override var onEnded: (() -> Unit)? = null

    override fun setTrack(mediaId: String, uri: String, playWhenReady: Boolean) {
        setQueue(listOf(ClientItem(mediaId, uri)), 0, playWhenReady)
    }

    var nextItem: ClientItem? = null

    override fun setNext(item: ClientItem?) {
        nextItem = item
    }

    override fun setQueue(items: List<ClientItem>, startIndex: Int, playWhenReady: Boolean) {
        this.items.clear()
        this.items += items
        nextItem = null
        val current = items.getOrNull(startIndex)
        mediaId = current?.mediaId
        uri = current?.uri
        positionMs = 0
        isPlaying = playWhenReady
        listener?.invoke(this)
    }

    override fun addMediaItem(index: Int, item: ClientItem) {
        val at = index.coerceIn(0, items.size)
        items.add(at, item)
        inserts += at to item
    }

    override fun seekToItem(index: Int, playWhenReady: Boolean) {
        val current = items.getOrNull(index)
        mediaId = current?.mediaId
        uri = current?.uri
        positionMs = 0
        isPlaying = playWhenReady
        listener?.invoke(this)
    }

    override fun pollPosition(): Long = positionMs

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
