// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.sirtypeofficial.nava.player.platform

import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import io.github.sirtypeofficial.nava.model.NavaDiagnostics
import io.github.sirtypeofficial.nava.model.NavaError
import java.util.concurrent.Executor

@OptIn(UnstableApi::class)
class MediaControllerPlayerClient(
    context: Context,
) : PlayerClient {
    private val appContext = context.applicationContext
    private val unknownArtist = appContext.getString(R.string.player_unknown_artist)
    private val unknownAlbum = appContext.getString(R.string.player_unknown_album)
    private val mainExecutor = Executor { command -> Handler(Looper.getMainLooper()).post(command) }
    private val future = MediaController.Builder(
        appContext,
        SessionToken(appContext, ComponentName(appContext, NavaPlaybackService::class.java)),
    ).buildAsync()
    private var controller: MediaController? = null
    private val pending = mutableListOf<Command>()

    override var isPlaying: Boolean = false
    override var positionMs: Long = 0
    override var durationMs: Long = 0
    override var error: NavaError? = null
    override var listener: ((PlayerClient) -> Unit)? = null
    override var onEnded: (() -> Unit)? = null
    override var onItemTransition: ((String, Boolean) -> Unit)? = null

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

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            pullTimeline()
            val id = mediaItem?.mediaId
            if (!id.isNullOrEmpty()) {
                onItemTransition?.invoke(id, reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO)
            }
            listener?.invoke(this@MediaControllerPlayerClient)
        }

        override fun onPlayerError(playbackError: PlaybackException) {
            NavaDiagnostics.error("PLR02", "playback error ${playbackError.errorCodeName}")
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
            pending.forEach { command -> apply(connected, command) }
            pending.clear()
            pullTimeline()
            listener?.invoke(this)
        }, mainExecutor)
    }

    override fun setTrack(mediaId: String, uri: String, playWhenReady: Boolean) {
        setQueue(listOf(ClientItem(mediaId, uri)), 0, playWhenReady)
    }

    override fun setQueue(
        items: List<ClientItem>,
        startIndex: Int,
        playWhenReady: Boolean,
        startPositionMs: Long,
    ) {
        positionMs = startPositionMs.coerceAtLeast(0L)
        isPlaying = playWhenReady
        dispatch(Command.Replace(items, startIndex, playWhenReady, positionMs), reset = true)
    }

    override fun setNext(item: ClientItem?) {
        dispatch(Command.SetNext(item), reset = false)
    }

    override fun addMediaItem(index: Int, item: ClientItem) {
        dispatch(Command.Insert(index, item), reset = false)
    }

    override fun removeMediaItem(index: Int) {
        dispatch(Command.Remove(index), reset = false)
    }

    override fun seekToItem(index: Int, playWhenReady: Boolean) {
        positionMs = 0
        isPlaying = playWhenReady
        dispatch(Command.SeekItem(index, playWhenReady), reset = false)
    }

    override fun play() {
        isPlaying = true
        val connected = controller
        if (connected == null) {
            val last = pending.lastOrNull()
            if (last is Command.Replace) pending[pending.lastIndex] = last.copy(playWhenReady = true)
            else pending += Command.Play
        } else {
            dispatch(Command.Play, reset = false)
        }
    }

    override fun pause() {
        isPlaying = false
        dispatch(Command.Pause, reset = false)
    }

    override fun seekTo(positionMs: Long) {
        this.positionMs = positionMs
        dispatch(Command.Seek(positionMs), reset = false)
    }

    override fun stop() {
        pending.clear()
        isPlaying = false
        positionMs = 0
        dispatch(Command.Stop, reset = false)
    }

    override fun pollPosition(): Long = readOnMainThread(
        onMain = Looper.myLooper() == Looper.getMainLooper(),
        post = { task -> Handler(Looper.getMainLooper()).post(task) },
        fallback = { positionMs },
    ) {
        pullTimeline()
        positionMs
    }

    private fun dispatch(command: Command, reset: Boolean) {
        val connected = controller
        if (connected == null) {
            if (reset) pending.clear()
            pending += command
            return
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            apply(connected, command)
        } else {
            mainExecutor.execute {
                val current = controller ?: return@execute
                apply(current, command)
            }
        }
    }

    private fun apply(connected: MediaController, command: Command) {
        when (command) {
            is Command.Replace -> {
                if (command.items.isEmpty()) {
                    connected.stop()
                    connected.clearMediaItems()
                    return
                }
                val media = command.items.map { it.toMediaItem() }
                val index = command.startIndex.coerceIn(0, media.lastIndex)
                // One ExoPlayer playlist. Media3 plays it gapless; ConcatenatingMediaSource is not used.
                connected.setMediaItems(media, index, command.positionMs)
                connected.prepare()
                connected.playWhenReady = command.playWhenReady
                error = null
            }
            is Command.Insert -> {
                val at = command.index.coerceIn(0, connected.mediaItemCount)
                connected.addMediaItem(at, command.item.toMediaItem())
            }
            is Command.Remove -> {
                if (command.index in 0 until connected.mediaItemCount) {
                    connected.removeMediaItem(command.index)
                }
            }
            is Command.SetNext -> prepareNext(connected, command.item)
            is Command.SeekItem -> {
                if (connected.mediaItemCount == 0) return
                val index = command.index.coerceIn(0, connected.mediaItemCount - 1)
                connected.seekTo(index, 0L)
                connected.playWhenReady = command.playWhenReady
            }
            Command.Play -> connected.play()
            Command.Pause -> connected.pause()
            is Command.Seek -> connected.seekTo(command.positionMs)
            Command.Stop -> {
                connected.stop()
                connected.clearMediaItems()
            }
        }
    }

    private fun pullTimeline() {
        val connected = controller ?: return
        val reported = connected.currentPosition.coerceAtLeast(0)
        val duration = connected.duration
        durationMs = if (duration < 0) 0 else duration
        isPlaying = connected.isPlaying
        val ready = connected.playbackState == Player.STATE_READY ||
            connected.playbackState == Player.STATE_ENDED
        // A restore seeks inside setMediaItems. Until the player is ready, currentPosition
        // can still read 0 and would wipe the position we just prepared.
        if (reported > 0L || ready || connected.isPlaying || positionMs == 0L) {
            positionMs = reported
        }
    }

    private fun ClientItem.toMediaItem(): MediaItem = toPlaybackItem(unknownArtist, unknownAlbum)

    private fun prepareNext(connected: MediaController, item: ClientItem?) {
        if (item == null) return
        val count = connected.mediaItemCount
        for (index in 0 until count) {
            if (connected.getMediaItemAt(index).mediaId == item.mediaId) return
        }
        val at = (connected.currentMediaItemIndex + 1).coerceIn(0, count)
        connected.addMediaItem(at, item.toMediaItem())
    }

    private sealed interface Command {
        data class Replace(
            val items: List<ClientItem>,
            val startIndex: Int,
            val playWhenReady: Boolean,
            val positionMs: Long,
        ) : Command

        data class Insert(val index: Int, val item: ClientItem) : Command
        data class Remove(val index: Int) : Command
        data class SetNext(val item: ClientItem?) : Command
        data class SeekItem(val index: Int, val playWhenReady: Boolean) : Command
        data object Play : Command
        data object Pause : Command
        data class Seek(val positionMs: Long) : Command
        data object Stop : Command
    }
}
