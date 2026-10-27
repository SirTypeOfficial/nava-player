// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.model.ErrorArea
import io.github.sirtypeofficial.nava.model.NoopCrashReporter
import io.github.sirtypeofficial.nava.model.reportSanitized
import io.github.sirtypeofficial.nava.player.PlayStatsRecorder
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.koin.core.context.GlobalContext

@OptIn(UnstableApi::class)
class NavaPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private var playCount: PlayCountBridge? = null
    private val playScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val controller: PlayerController by lazy { GlobalContext.get().get<PlayerController>() }

    override fun onCreate() {
        super.onCreate()
        // Single ExoPlayer playlist via setMediaItems. Gapless is Media3's default.
        // ConcatenatingMediaSource is not used. Crossfade is not implemented.
        val client = GlobalContext.getOrNull()?.getOrNull<TelegramClient>()
        val playerBuilder = ExoPlayer.Builder(this)
        if (client != null) {
            playerBuilder.setMediaSourceFactory(DefaultMediaSourceFactory(navaDataSourceFactory(this, client)))
        }
        val exoPlayer = playerBuilder
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        exoPlayer.addListener(playerErrorListener)
        player = exoPlayer
        val bridge = PlayCountBridge(
            player = exoPlayer,
            scope = playScope,
            recorder = { GlobalContext.getOrNull()?.getOrNull<PlayStatsRecorder>() },
        )
        bridge.start()
        playCount = bridge
        val sessionPlayer = object : ForwardingPlayer(exoPlayer) {
            override fun seekToNext() {
                controller.next()
            }

            override fun seekToPrevious() {
                controller.previous()
            }
        }
        mediaSession = MediaSession.Builder(this, sessionPlayer).build()
        val notifications = DefaultMediaNotificationProvider.Builder(this).build()
        notifications.setSmallIcon(android.R.drawable.ic_media_play)
        setMediaNotificationProvider(notifications)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val current = player
        if (current == null || !current.playWhenReady || current.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        playCount?.stop()
        playCount = null
        playScope.cancel()
        player?.removeListener(playerErrorListener)
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        super.onDestroy()
    }

    private val playerErrorListener = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            val reporter = GlobalContext.getOrNull()?.getOrNull<CrashReporter>() ?: NoopCrashReporter
            reporter.reportSanitized(ErrorArea.Player, error)
            reporter.breadcrumb(error.errorCodeName)
        }
    }
}
