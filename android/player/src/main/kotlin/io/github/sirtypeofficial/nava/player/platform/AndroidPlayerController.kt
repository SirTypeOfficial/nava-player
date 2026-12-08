// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.NavaDiagnostics
import io.github.sirtypeofficial.nava.model.NavaError
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.GaplessSuccessor
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.PlayerState
import io.github.sirtypeofficial.nava.player.QueueEndKind
import io.github.sirtypeofficial.nava.player.RepeatMode
import io.github.sirtypeofficial.nava.player.QueueEntry
import io.github.sirtypeofficial.nava.player.decideTrackEnd
import io.github.sirtypeofficial.nava.player.gaplessSuccessor
import io.github.sirtypeofficial.nava.player.SleepTick
import io.github.sirtypeofficial.nava.player.SleepTimer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AndroidPlayerController(
    private val queue: DefaultQueueManager,
    private val client: PlayerClient,
    private val sleep: SleepTimer = SleepTimer(clock = { 0L }),
    private val uriOf: (CopyId) -> String? = ::localContentUri,
    private val metaOf: (CopyId) -> PlaybackMetadata? = { null },
    private val blocked: (String) -> Boolean = { false },
    private val present: (String) -> Boolean = { true },
) : PlayerController {
    private val stateFlow = MutableStateFlow(publishValue())
    override val state: StateFlow<PlayerState> = stateFlow.asStateFlow()
    private var loadedIds: List<String> = emptyList()

    init {
        client.listener = { publish() }
        client.onEnded = { handleEnded() }
        client.onItemTransition = { mediaId, automatic -> syncToPlayer(mediaId, automatic) }
    }

    override fun play(request: PlayRequest) {
        queue.play(request)
        show(queue.snapshot.value.currentIndex, play = true)
    }

    override fun toggle() {
        if (client.isPlaying) client.pause() else client.play()
        publish()
    }

    override fun pause() {
        client.pause()
        publish()
    }

    override fun seekTo(positionMs: Long) {
        client.seekTo(positionMs)
        publish()
    }

    override fun next() {
        val before = queue.snapshot.value
        val decision = decideTrackEnd(
            currentIndex = before.currentIndex,
            lastIndex = before.entries.lastIndex,
            repeat = before.repeat,
            autoplay = before.autoplay,
            stopAtEnd = before.stopAtEnd,
            skipping = true,
        )
        val index = queue.skipNext()
        if ((decision.kind == QueueEndKind.Advance || decision.kind == QueueEndKind.Wrap) && index != null) {
            show(index, play = true)
        } else {
            client.pause()
            applyGapless(queue.snapshot.value.currentIndex)
        }
        publish()
    }

    override fun previous() {
        val before = queue.snapshot.value.currentIndex
        val index = queue.skipPrevious(client.positionMs) ?: return
        if (index == before) client.seekTo(0) else show(index, client.isPlaying)
        publish()
    }

    override fun jumpTo(index: Int) {
        queue.jump(index)
        show(queue.snapshot.value.currentIndex, client.isPlaying)
    }

    override fun playNext(copyId: CopyId) {
        val wasEmpty = queue.snapshot.value.entries.isEmpty() || queue.snapshot.value.currentIndex < 0
        val before = queue.snapshot.value.entries.map { it.entryId }.toSet()
        queue.playNext(copyId)
        if (wasEmpty) {
            show(queue.snapshot.value.currentIndex, play = true)
        } else {
            insertNew(before, copyId)
        }
    }

    override fun addToQueue(copyId: CopyId) {
        val wasEmpty = queue.snapshot.value.entries.isEmpty() || queue.snapshot.value.currentIndex < 0
        val before = queue.snapshot.value.entries.map { it.entryId }.toSet()
        queue.addToQueue(copyId)
        if (wasEmpty) {
            show(queue.snapshot.value.currentIndex, play = true)
        } else {
            insertNew(before, copyId)
        }
    }

    override fun move(from: Int, to: Int) {
        queue.move(from, to)
        show(queue.snapshot.value.currentIndex, client.isPlaying)
    }

    override fun removeAt(index: Int) {
        if (index !in queue.snapshot.value.entries.indices) return
        removeLoadedAt(index)
    }

    override fun dropQueued(copyId: CopyId): Boolean {
        var removed = false
        while (true) {
            val entries = queue.snapshot.value.entries
            var index = -1
            for (i in entries.indices.reversed()) {
                if (entries[i].copyId == copyId) {
                    index = i
                    break
                }
            }
            if (index < 0) return removed
            removeLoadedAt(index)
            removed = true
        }
    }

    override fun setShuffle(enabled: Boolean) {
        queue.setShuffle(enabled)
        show(queue.snapshot.value.currentIndex, client.isPlaying)
    }

    override fun cycleRepeat() {
        queue.cycleRepeat()
        applyGapless(queue.snapshot.value.currentIndex)
        publish()
    }

    override fun setAutoplay(enabled: Boolean) {
        queue.setAutoplay(enabled)
        applyGapless(queue.snapshot.value.currentIndex)
        publish()
    }

    override fun setStopAtEnd(enabled: Boolean) {
        queue.setStopAtEnd(enabled)
        applyGapless(queue.snapshot.value.currentIndex)
        publish()
    }

    override fun clearUpcomingContext() {
        queue.clearUpcomingContext()
        val after = queue.snapshot.value
        if (after.entries.isEmpty() || after.currentIndex < 0) {
            loadedIds = emptyList()
            client.setNext(null)
            client.stop()
            publish()
        } else {
            show(after.currentIndex, client.isPlaying)
        }
    }

    override fun stop() {
        sleep.onStop()
        queue.stop()
        loadedIds = emptyList()
        client.setNext(null)
        client.stop()
        publish()
    }

    override fun restorePaused(
        ids: List<CopyId>,
        index: Int,
        positionMs: Long,
        shuffle: Boolean,
        repeat: RepeatMode,
    ) {
        if (ids.isEmpty()) return
        val start = index.coerceIn(0, ids.lastIndex)
        val kept = ArrayList<Pair<Int, CopyId>>(ids.size)
        for (i in ids.indices) {
            val uri = uriOf(ids[i]) ?: continue
            if (!present(uri)) continue
            kept += i to ids[i]
        }
        if (kept.isEmpty()) return
        val exact = kept.indexOfFirst { it.first == start }
        val newIndex = when {
            exact >= 0 -> exact
            else -> kept.indexOfFirst { it.first > start }.let { if (it >= 0) it else kept.lastIndex }
        }
        queue.restorePausedQueue(kept.map { it.second }, newIndex, shuffle, repeat)
        show(newIndex, play = false, startPositionMs = positionMs.coerceAtLeast(0L))
        publish()
    }

    fun skipUnavailable() {
        val index = queue.snapshot.value.currentIndex
        show(index.coerceAtLeast(0), client.isPlaying)
    }

    /** The player moved by itself (gapless auto-advance, Bluetooth, Android Auto). Follow it. */
    fun syncToPlayer(mediaId: String, automatic: Boolean) {
        val snap = queue.snapshot.value
        val current = snap.entries.getOrNull(snap.currentIndex)
        if (current?.copyId?.value == mediaId) {
            publish()
            return
        }
        val following = snap.currentIndex + 1
        val index = if (snap.entries.getOrNull(following)?.copyId?.value == mediaId) {
            following
        } else {
            snap.entries.indexOfFirst { it.copyId.value == mediaId }
        }
        if (index < 0) {
            NavaDiagnostics.warn("PLR01", "player moved to an item not in the queue (size ${snap.entries.size})")
            publish()
            return
        }
        if (automatic && sleep.onTrackEnded() is SleepTick.Fire) client.pause()
        queue.jump(index)
        applyGapless(index)
        publish()
    }

    fun polledPosition(): Long = client.pollPosition()

    private fun handleEnded() {
        if (sleep.onTrackEnded() is SleepTick.Fire) {
            client.pause()
            publish()
            return
        }
        val before = queue.snapshot.value
        val decision = decideTrackEnd(
            currentIndex = before.currentIndex,
            lastIndex = before.entries.lastIndex,
            repeat = before.repeat,
            autoplay = before.autoplay,
            stopAtEnd = before.stopAtEnd,
            skipping = false,
        )
        queue.onTrackEnded()
        val after = queue.snapshot.value
        when (decision.kind) {
            QueueEndKind.RepeatCurrent -> {
                client.seekTo(0)
                client.play()
                applyGapless(after.currentIndex)
            }
            QueueEndKind.Advance, QueueEndKind.Wrap -> show(after.currentIndex, play = true)
            QueueEndKind.FillNextUp, QueueEndKind.Stop -> {
                client.pause()
                applyGapless(after.currentIndex)
            }
        }
        publish()
    }

    private fun insertNew(beforeIds: Set<String>, copyId: CopyId) {
        val snap = queue.snapshot.value
        val at = snap.entries.indexOfFirst { it.entryId !in beforeIds }
        val uri = uriOf(copyId)
        if (uri != null && blocked(uri)) {
            val added = queue.snapshot.value.entries.indexOfFirst { it.entryId !in beforeIds }
            if (added >= 0) queue.removeAt(added)
            val after = queue.snapshot.value
            if (after.entries.isEmpty() || after.currentIndex < 0) {
                loadedIds = emptyList()
                client.error = NavaError.Playback.ShizukuStopped
                client.pause()
            }
            publish()
            return
        }
        if (at < 0 || uri == null || loadedIds.isEmpty()) {
            show(snap.currentIndex, client.isPlaying)
            return
        }
        client.addMediaItem(at, itemFor(copyId, uri))
        loadedIds = snap.entries.map { it.copyId.value }
        publish()
    }

    /**
     * Drops one queue slot. When the loaded playlist matches the queue, the player removes that
     * index only. Replacing the playlist would read metadata for every remaining song and resend
     * the session queue.
     */
    private fun removeLoadedAt(index: Int) {
        val before = queue.snapshot.value
        val beforeIds = loadedIds
        val current = before.currentIndex
        queue.removeAt(index)
        val after = queue.snapshot.value
        if (after.entries.isEmpty()) {
            loadedIds = emptyList()
            sleep.onStop()
            client.stop()
            publish()
            return
        }
        if (beforeIds.size == before.entries.size && index in beforeIds.indices) {
            client.removeMediaItem(index)
            val nextIds = ArrayList<String>(beforeIds.size - 1)
            for (i in beforeIds.indices) {
                if (i != index) nextIds.add(beforeIds[i])
            }
            loadedIds = nextIds
            if (index == current || index == current + 1) applyGapless(after.currentIndex)
            publish()
            return
        }
        show(after.currentIndex, client.isPlaying)
    }

    private fun show(index: Int, play: Boolean, stripping: Boolean = true, startPositionMs: Long = 0L) {
        if (stripping && stripBlocked()) {
            val after = queue.snapshot.value
            if (after.entries.isEmpty()) {
                loadedIds = emptyList()
                client.error = NavaError.Playback.ShizukuStopped
                client.pause()
                publish()
                return
            }
            val sameSong = after.currentIndex == index
            show(
                after.currentIndex.coerceAtLeast(0),
                play,
                stripping = false,
                startPositionMs = if (sameSong) startPositionMs else 0L,
            )
            return
        }
        val snap = queue.snapshot.value
        val entry = snap.entries.getOrNull(index)
        if (entry == null) {
            loadedIds = emptyList()
            client.stop()
            publish()
            return
        }

        // Same queue already loaded: seek only. Building every item reads metadata for the whole queue.
        val sameIds = snap.entries.size == loadedIds.size &&
            snap.entries.indices.all { snap.entries[it].copyId.value == loadedIds[it] }
        if (sameIds && index in loadedIds.indices) {
            client.error = null
            client.seekToItem(index, play)
            if (startPositionMs > 0L) client.seekTo(startPositionMs)
            applyGapless(index)
            publish()
            return
        }
        val items = ArrayList<ClientItem>(snap.entries.size)
        for (item in snap.entries) {
            val uri = uriOf(item.copyId)
            if (uri == null) {
                showSingle(entry, play)
                return
            }
            items += itemFor(item.copyId, uri)
        }
        val ids = items.map { it.mediaId }
        client.error = null
        if (ids == loadedIds && index in items.indices) {
            client.seekToItem(index, play)
            if (startPositionMs > 0L) client.seekTo(startPositionMs)
        } else {
            loadedIds = ids
            client.setQueue(items, index, play, startPositionMs)
        }
        applyGapless(index)
        publish()
    }

    private fun stripBlocked(): Boolean {
        val entries = queue.snapshot.value.entries
        val blockedIndexes = entries.indices.filter { index ->
            val uri = uriOf(entries[index].copyId)
            uri != null && blocked(uri)
        }
        if (blockedIndexes.isEmpty()) return false
        blockedIndexes.asReversed().forEach { queue.removeAt(it) }
        return true
    }

    private fun showSingle(entry: QueueEntry, play: Boolean) {
        val uri = uriOf(entry.copyId)
        if (uri == null) {
            NavaDiagnostics.error("PLR03", "song has no playable uri")
            client.error = NavaError.Playback.NotPlayable
            client.pause()
            loadedIds = emptyList()
            publish()
            return
        }
        client.error = null
        loadedIds = listOf(entry.copyId.value)
        client.setQueue(listOf(itemFor(entry.copyId, uri)), 0, play)
        applyGapless(0)
        publish()
    }

    private fun itemFor(copyId: CopyId, uri: String): ClientItem {
        val meta = metaOf(copyId)
        return ClientItem(
            mediaId = copyId.value,
            uri = uri,
            title = meta?.title,
            artist = meta?.artist,
            albumTitle = meta?.albumTitle,
            albumArtist = meta?.albumArtist,
            durationMs = meta?.durationMs,
            artworkUri = meta?.artworkUri,
        )
    }

    private fun publish() {
        stateFlow.value = publishValue()
    }

    private fun publishValue(): PlayerState {
        val snap = queue.snapshot.value
        return PlayerState(
            queue = snap.entries,
            currentIndex = snap.currentIndex,
            isPlaying = client.isPlaying,
            positionMs = client.positionMs,
            durationMs = client.durationMs,
            shuffle = snap.shuffle,
            repeat = snap.repeat,
            speed = 1f,
            error = client.error,
            autoplay = snap.autoplay,
            stopAtEnd = snap.stopAtEnd,
            contextLabel = snap.contextLabel,
        )
    }

    private fun applyGapless(index: Int) {
        val snap = queue.snapshot.value
        val successor = gaplessSuccessor(
            currentIndex = index,
            lastIndex = snap.entries.lastIndex,
            repeat = snap.repeat,
            autoplay = snap.autoplay,
            stopAtEnd = snap.stopAtEnd,
        )
        val item = when (successor) {
            is GaplessSuccessor.Index -> {
                val entry = snap.entries.getOrNull(successor.index)
                val uri = entry?.let { uriOf(it.copyId) }
                if (entry == null || uri == null) null else itemFor(entry.copyId, uri)
            }
            GaplessSuccessor.NextUp, GaplessSuccessor.None -> null
        }
        client.setNext(item)
    }
}
