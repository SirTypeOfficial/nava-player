// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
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
import io.github.sirtypeofficial.nava.settings.AudioSettings
import io.github.sirtypeofficial.nava.settings.ReplayGainTags
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

@OptIn(UnstableApi::class)
class NavaPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private var playCount: PlayCountBridge? = null
    private var equalizer: EqualizerEffect? = null
    private var audioRunning = true
    private val latestAudio = AtomicReference(AudioSettings())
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
            .setHandleAudioBecomingNoisy(PauseOnNoisy.enabled.get())
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        exoPlayer.addListener(playerErrorListener)
        val status = GlobalContext.getOrNull()?.getOrNull<EqualizerStatus>() ?: EqualizerStatus()
        val effect = EqualizerEffect(status)
        equalizer = effect
        val binding = AudioEffectBinding(effect)
        val sink = ExoAudioSink(exoPlayer)
        fun push(audio: AudioSettings) {
            if (!audioRunning) return
            latestAudio.set(audio)
            applyPlaybackAudio(sink, audio, ReplayGainTags(), binding)
            effect.apply(audio)
        }
        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                push(latestAudio.get())
            }
        })
        playScope.launch {
            val settings = GlobalContext.getOrNull()?.getOrNull<SettingsRepository>() ?: return@launch
            settings.audioSettings.collect { push(it) }
        }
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
        audioRunning = false
        equalizer?.release()
        equalizer = null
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

@OptIn(UnstableApi::class)
private class ExoAudioSink(
    private val player: ExoPlayer,
) : PlaybackAudioSink {
    override var skipSilence: Boolean
        get() = player.skipSilenceEnabled
        set(value) {
            player.skipSilenceEnabled = value
        }
    override var speed: Float = player.playbackParameters.speed
        set(value) {
            field = value
            push()
        }
    override var pitch: Float = player.playbackParameters.pitch
        set(value) {
            field = value
            push()
        }
    override var volume: Float
        get() = player.volume
        set(value) {
            player.volume = value
        }
    override val sessionId: Int
        get() = player.audioSessionId

    private fun push() {
        player.playbackParameters = PlaybackParameters(speed, pitch)
    }
}
