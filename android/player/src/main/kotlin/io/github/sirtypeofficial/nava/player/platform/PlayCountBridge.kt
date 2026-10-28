// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.sirtypeofficial.nava.player.platform

import android.os.Handler
import android.os.Looper
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import io.github.sirtypeofficial.nava.player.PlayCountTracker
import io.github.sirtypeofficial.nava.player.PlayStatsRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlayCountBridge(
    private val player: Player,
    private val scope: CoroutineScope,
    private val recorder: () -> PlayStatsRecorder?,
    private val clock: () -> Long = System::currentTimeMillis,
) : Player.Listener, Runnable {
    private val tracker = PlayCountTracker(clock)
    private val handler = Handler(Looper.getMainLooper())

    fun start() {
        player.addListener(this)
        handler.post(this)
    }

    fun stop() {
        player.removeListener(this)
        handler.removeCallbacks(this)
    }

    override fun run() {
        sample()
        handler.postDelayed(this, SAMPLE_MS)
    }

    override fun onEvents(player: Player, events: Player.Events) {
        sample()
    }

    private fun sample() {
        val visitId = player.currentMediaItem?.mediaId ?: return
        val at = tracker.onPosition(
            visitId,
            player.currentPosition.coerceAtLeast(0L),
            player.duration,
        ) ?: return
        val sink = recorder() ?: return
        scope.launch(Dispatchers.IO) {
            sink.recordPlay(visitId, at)
        }
    }

    private companion object {
        const val SAMPLE_MS: Long = 1_000L
    }
}
