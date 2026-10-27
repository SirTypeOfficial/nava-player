// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.NavaError
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.PlayerState
import io.github.sirtypeofficial.nava.player.RepeatMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AndroidPlayerController(
    private val queue: DefaultQueueManager,
    private val client: PlayerClient,
    private val uriOf: (CopyId) -> String? = ::localContentUri,
) : PlayerController {
    private val stateFlow = MutableStateFlow(publishValue())
    override val state: StateFlow<PlayerState> = stateFlow.asStateFlow()

    init {
        client.listener = { publish() }
        client.onEnded = { handleEnded() }
    }

    override fun play(request: PlayRequest) {
        queue.play(request)
        loadCurrent(play = true)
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
        if (index == null) client.pause() else loadIndex(index, play = true)
        publish()
    }

    override fun previous() {
        val before = queue.snapshot.value.currentIndex
        val index = queue.skipPrevious(client.positionMs) ?: return
        if (index == before) client.seekTo(0) else loadIndex(index, client.isPlaying)
        publish()
    }

    override fun jumpTo(index: Int) {
        queue.jump(index)
        loadIndex(queue.snapshot.value.currentIndex, client.isPlaying)
        publish()
    }

    override fun playNext(copyId: CopyId) {
        val wasEmpty = queue.snapshot.value.entries.isEmpty()
        queue.playNext(copyId)
        if (wasEmpty) loadCurrent(play = true) else publish()
    }

    override fun addToQueue(copyId: CopyId) {
        val wasEmpty = queue.snapshot.value.entries.isEmpty()
        queue.addToQueue(copyId)
        if (wasEmpty) loadCurrent(play = true) else publish()
    }

    override fun move(from: Int, to: Int) {
        queue.move(from, to)
        publish()
    }

    override fun removeAt(index: Int) {
        val beforeId = currentEntryId()
        queue.removeAt(index)
        val after = queue.snapshot.value
        when {
            after.entries.isEmpty() -> client.stop()
            currentEntryId() != beforeId -> loadIndex(after.currentIndex, client.isPlaying)
        }
        publish()
    }

    override fun setShuffle(enabled: Boolean) {
        queue.setShuffle(enabled)
        publish()
    }

    override fun cycleRepeat() {
        queue.cycleRepeat()
        publish()
    }

    override fun stop() {
        queue.stop()
        client.stop()
        publish()
    }

    private fun handleEnded() {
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
                loadIndex(after.currentIndex, play = true)
            else -> client.pause()
        }
        publish()
    }

    private fun loadCurrent(play: Boolean) {
        loadIndex(queue.snapshot.value.currentIndex, play)
    }

    private fun loadIndex(index: Int, play: Boolean) {
        val entry = queue.snapshot.value.entries.getOrNull(index)
        if (entry == null) {
            client.stop()
            publish()
            return
        }
        val uri = uriOf(entry.copyId)
        if (uri == null) {
            client.error = NavaError.Playback.NotPlayable
            client.pause()
            publish()
            return
        }
        client.error = null
        client.setTrack(entry.copyId.value, uri, play)
        publish()
    }

    private fun currentEntryId(): String? {
        val snap = queue.snapshot.value
        return snap.entries.getOrNull(snap.currentIndex)?.entryId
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
