// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.NavaError
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.PlayerState
import io.github.sirtypeofficial.nava.player.QueueEntry
import io.github.sirtypeofficial.nava.player.RepeatMode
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
) : PlayerController {
    private val stateFlow = MutableStateFlow(publishValue())
    override val state: StateFlow<PlayerState> = stateFlow.asStateFlow()
    private var loadedIds: List<String> = emptyList()

    init {
        client.listener = { publish() }
        client.onEnded = { handleEnded() }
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
        val index = queue.skipNext()
        if (index == null) client.pause() else show(index, play = true)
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
        queue.removeAt(index)
        val after = queue.snapshot.value
        if (after.entries.isEmpty()) {
            loadedIds = emptyList()
            sleep.onStop()
            client.stop()
            publish()
        } else {
            show(after.currentIndex, client.isPlaying)
        }
    }

    override fun setShuffle(enabled: Boolean) {
        queue.setShuffle(enabled)
        show(queue.snapshot.value.currentIndex, client.isPlaying)
    }

    override fun cycleRepeat() {
        queue.cycleRepeat()
        publish()
    }

    override fun stop() {
        sleep.onStop()
        queue.stop()
        loadedIds = emptyList()
        client.stop()
        publish()
    }

    override fun restorePaused(ids: List<CopyId>, index: Int, positionMs: Long) {
        if (ids.isEmpty()) return
        val start = index.coerceIn(0, ids.lastIndex)
        queue.play(PlayRequest(ids, start, null, false))
        show(start, play = false)
        client.seekTo(positionMs)
        publish()
    }

    fun skipUnavailable() {
        val index = queue.snapshot.value.currentIndex
        show(index.coerceAtLeast(0), client.isPlaying)
    }

    fun polledPosition(): Long = client.pollPosition()

    private fun handleEnded() {
        if (sleep.onTrackEnded() is SleepTick.Fire) {
            client.pause()
            publish()
            return
        }
        val before = queue.snapshot.value
        queue.onTrackEnded()
        val after = queue.snapshot.value
        when {
            before.repeat == RepeatMode.One -> {
                client.seekTo(0)
                client.play()
            }
            after.currentIndex != before.currentIndex ||
                (before.repeat == RepeatMode.All && before.currentIndex == before.entries.lastIndex) ->
                show(after.currentIndex, play = true)
            else -> client.pause()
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

    private fun show(index: Int, play: Boolean) {
        show(index, play, stripping = true)
    }

    private fun show(index: Int, play: Boolean, stripping: Boolean) {
        if (stripping && stripBlocked()) {
            val after = queue.snapshot.value
            if (after.entries.isEmpty()) {
                loadedIds = emptyList()
                client.error = NavaError.Playback.ShizukuStopped
                client.pause()
                publish()
                return
            }
            show(after.currentIndex.coerceAtLeast(0), play, stripping = false)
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
        } else {
            loadedIds = ids
            client.setQueue(items, index, play)
        }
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
            client.error = NavaError.Playback.NotPlayable
            client.pause()
            loadedIds = emptyList()
            publish()
            return
        }
        client.error = null
        loadedIds = listOf(entry.copyId.value)
        client.setQueue(listOf(itemFor(entry.copyId, uri)), 0, play)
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
        )
    }
}
