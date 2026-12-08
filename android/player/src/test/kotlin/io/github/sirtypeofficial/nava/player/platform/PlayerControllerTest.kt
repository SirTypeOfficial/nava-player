// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.CopyIds
import io.github.sirtypeofficial.nava.model.NavaError
import io.github.sirtypeofficial.nava.player.ArmedSleep
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.RepeatMode
import io.github.sirtypeofficial.nava.player.SleepTimer
import io.github.sirtypeofficial.nava.player.SleepTimerMode
import io.github.sirtypeofficial.nava.player.SleepTimerStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
        controller.restorePaused(
            listOf(CopyId("ms:external:1"), CopyId("ms:external:2")),
            1,
            12_000,
            shuffle = true,
            repeat = RepeatMode.All,
        )
        assertFalse(controller.state.value.isPlaying)
        assertEquals(1, controller.state.value.currentIndex)
        assertEquals(12_000L, controller.state.value.positionMs)
        assertEquals(12_000L, fake.positionMs)
        assertEquals(listOf("ms:external:1", "ms:external:2"), fake.items.map { it.mediaId })
        assertTrue(controller.state.value.shuffle)
        assertEquals(RepeatMode.All, controller.state.value.repeat)
    }

    @Test
    fun restoreSkipsAMissingFileAndKeepsThePosition() {
        val fake = FakePlayerClient()
        val controller = AndroidPlayerController(
            DefaultQueueManager(),
            fake,
            uriOf = { id -> if (id.value == "gone") null else "content://media/external/audio/media/${id.value}" },
            present = { uri -> !uri.endsWith("later") },
        )
        controller.restorePaused(
            listOf(CopyId("gone"), CopyId("keep"), CopyId("later")),
            0,
            9_500,
            shuffle = true,
            repeat = RepeatMode.One,
        )
        assertEquals(listOf("keep"), fake.items.map { it.mediaId })
        assertEquals(9_500L, fake.positionMs)
        assertFalse(controller.state.value.isPlaying)
        assertEquals(0, controller.state.value.currentIndex)
        assertTrue(controller.state.value.shuffle)
        assertEquals(RepeatMode.One, controller.state.value.repeat)
        assertEquals(listOf("keep"), controller.state.value.queue.map { it.copyId.value })
    }

    @Test
    fun restoreDoesNothingWhenEveryFileIsGone() {
        val fake = FakePlayerClient()
        val controller = AndroidPlayerController(
            DefaultQueueManager(),
            fake,
            uriOf = { null },
        )
        controller.restorePaused(listOf(CopyId("gone")), 0, 4_000)
        assertTrue(fake.items.isEmpty())
        assertTrue(controller.state.value.queue.isEmpty())
        assertFalse(controller.state.value.isPlaying)
    }

    @Test
    fun flushSavesThePolledPositionShuffleAndRepeat() {
        val fake = FakePlayerClient()
        val controller = AndroidPlayerController(DefaultQueueManager(), fake)
        controller.play(PlayRequest(listOf(CopyId("ms:external:1"), CopyId("ms:external:2")), 0, null, false))
        controller.setShuffle(true)
        controller.cycleRepeat()
        fake.positionMs = 42_000
        val file = File.createTempFile("nava-resume", ".txt")
        file.deleteOnExit()
        val resume = PlaybackResume(
            controller = controller,
            store = FileResumeStore(file),
            sleep = SleepTimer(clock = { 0L }),
            sleepStore = object : SleepTimerStore {
                override fun read(): ArmedSleep? = null
                override fun write(armed: ArmedSleep?) = Unit
            },
            scope = CoroutineScope(Dispatchers.Unconfined),
        )
        resume.flush()
        val saved = FileResumeStore(file).read()
        assertEquals(42_000L, saved!!.positionMs)
        assertEquals(listOf("ms:external:1", "ms:external:2"), saved.mediaIds)
        assertEquals(0, saved.index)
        assertTrue(saved.shuffle)
        assertEquals(RepeatMode.All, saved.repeat)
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

    @Test
    fun nextOnAnUnchangedQueueDoesNotRereadTheWholeQueue() {
        val fake = FakePlayerClient()
        var metaCalls = 0
        val controller = AndroidPlayerController(
            DefaultQueueManager(),
            fake,
            metaOf = { metaCalls++; null },
        )
        val ids = (1L..50L).map { CopyIds.mediaStore("external", it) }
        controller.play(PlayRequest(ids, 0, "Songs", false))
        assertEquals(50, fake.items.size)
        metaCalls = 0
        controller.next()
        controller.next()
        controller.next()
        assertEquals(ids[3].value, fake.mediaId)
        assertEquals(50, fake.items.size)
        assertTrue("metadata reads per skip should be tiny, was $metaCalls", metaCalls <= 3)
    }

    @Test
    fun hidingOneSongInALargeQueueDoesNotReplaceThePlaylist() {
        val fake = FakePlayerClient()
        var metaCalls = 0
        val controller = AndroidPlayerController(
            DefaultQueueManager(),
            fake,
            uriOf = { copyId -> "content://nava/${copyId.value}" },
            metaOf = {
                metaCalls++
                null
            },
        )
        val ids = ArrayList<CopyId>(5_000)
        for (index in 1..5_000) ids.add(CopyId("ms:$index"))
        controller.play(PlayRequest(ids, 0, "Songs", false))
        val replacements = fake.replacements
        val metas = metaCalls
        assertEquals(1, replacements)
        assertEquals(5_000, controller.state.value.queue.size)

        assertEquals(false, controller.dropQueued(CopyId("not-in-the-library")))
        assertEquals(replacements, fake.replacements)
        assertEquals(0, fake.removedIndexes.size)
        assertEquals(metas, metaCalls)
        assertEquals(5_000, controller.state.value.queue.size)

        assertEquals(true, controller.dropQueued(CopyId("ms:2500")))
        assertEquals(replacements, fake.replacements)
        assertEquals(listOf(2499), fake.removedIndexes)
        assertEquals(4_999, controller.state.value.queue.size)
        assertTrue(metaCalls - metas <= 1)
        assertEquals(false, controller.state.value.queue.any { it.copyId.value == "ms:2500" })
    }
}

private class FakePlayerClient : PlayerClient {
    val items = mutableListOf<ClientItem>()
    val inserts = mutableListOf<Pair<Int, ClientItem>>()
    val removedIndexes = mutableListOf<Int>()
    var replacements = 0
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

    override fun setQueue(
        items: List<ClientItem>,
        startIndex: Int,
        playWhenReady: Boolean,
        startPositionMs: Long,
    ) {
        replacements++
        this.items.clear()
        this.items += items
        nextItem = null
        val current = items.getOrNull(startIndex)
        mediaId = current?.mediaId
        uri = current?.uri
        positionMs = startPositionMs.coerceAtLeast(0L)
        isPlaying = playWhenReady
        listener?.invoke(this)
    }

    override fun addMediaItem(index: Int, item: ClientItem) {
        val at = index.coerceIn(0, items.size)
        items.add(at, item)
        inserts += at to item
    }

    override fun removeMediaItem(index: Int) {
        removedIndexes += index
        if (index in items.indices) items.removeAt(index)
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
