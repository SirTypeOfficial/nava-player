// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import io.github.sirtypeofficial.nava.model.NavaError
import java.util.concurrent.Executor

@OptIn(UnstableApi::class)
class MediaControllerPlayerClient(
    context: Context,
) : PlayerClient {
    private val appContext = context.applicationContext
    private val mainExecutor = Executor { command -> Handler(Looper.getMainLooper()).post(command) }
    private val future = MediaController.Builder(
        appContext,
        SessionToken(appContext, ComponentName(appContext, NavaPlaybackService::class.java)),
    ).buildAsync()
    private var controller: MediaController? = null
    private var pending: Pending? = null

    override var isPlaying: Boolean = false
    override var positionMs: Long = 0
    override var durationMs: Long = 0
    override var error: NavaError? = null
    override var listener: ((PlayerClient) -> Unit)? = null
    override var onEnded: (() -> Unit)? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
            pullTimeline()
            listener?.invoke(this@MediaControllerPlayerClient)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            pullTimeline()
            if (playbackState == Player.STATE_ENDED) onEnded?.invoke()
            listener?.invoke(this@MediaControllerPlayerClient)
        }

        override fun onPlayerError(playbackError: PlaybackException) {
            error = NavaError.Playback.Decoder
            isPlaying = false
            listener?.invoke(this@MediaControllerPlayerClient)
        }
    }

    init {
        future.addListener({
            val connected = future.get()
            controller = connected
            connected.addListener(playerListener)
            pending?.let { command -> apply(connected, command) }
            pending = null
            pullTimeline()
            listener?.invoke(this)
        }, mainExecutor)
    }

    override fun setTrack(mediaId: String, uri: String, playWhenReady: Boolean) {
        val command = Pending(mediaId, uri, playWhenReady)
        val connected = controller
        if (connected == null) pending = command else apply(connected, command)
    }

    override fun play() {
        controller?.play()
        if (controller == null) pending = pending?.copy(playWhenReady = true)
    }

    override fun pause() {
        controller?.pause()
        isPlaying = false
    }

    override fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
        this.positionMs = positionMs
    }

    override fun stop() {
        controller?.stop()
        controller?.clearMediaItems()
        pending = null
        isPlaying = false
        positionMs = 0
    }

    private fun apply(connected: MediaController, command: Pending) {
        val item = MediaItem.Builder()
            .setMediaId(command.mediaId)
            .setUri(command.uri)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(command.mediaId).build())
            .build()
        connected.setMediaItem(item)
        connected.prepare()
        connected.playWhenReady = command.playWhenReady
        if (command.playWhenReady) connected.play()
        error = null
    }

    private fun pullTimeline() {
        val connected = controller ?: return
        positionMs = connected.currentPosition.coerceAtLeast(0)
        val duration = connected.duration
        durationMs = if (duration < 0) 0 else duration
        isPlaying = connected.isPlaying
    }

    private data class Pending(val mediaId: String, val uri: String, val playWhenReady: Boolean)
}
