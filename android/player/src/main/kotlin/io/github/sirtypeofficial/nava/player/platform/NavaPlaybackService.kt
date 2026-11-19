// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.sirtypeofficial.nava.player.platform

import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import io.github.sirtypeofficial.nava.database.LibraryDao
import io.github.sirtypeofficial.nava.database.ReplayGainRow
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.model.ErrorArea
import io.github.sirtypeofficial.nava.model.NoopCrashReporter
import io.github.sirtypeofficial.nava.model.reportSanitized
import io.github.sirtypeofficial.nava.player.LOUDNESS_MIN_PLAYED_MS
import io.github.sirtypeofficial.nava.player.LoudnessStore
import io.github.sirtypeofficial.nava.player.PlayStatsRecorder
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.shouldRememberLoudness
import io.github.sirtypeofficial.nava.player.SleepTick
import io.github.sirtypeofficial.nava.player.SleepTimer
import io.github.sirtypeofficial.nava.player.composeSleepVolume
import io.github.sirtypeofficial.nava.player.sleepSessionSnapshot
import io.github.sirtypeofficial.nava.settings.AudioSettings
import io.github.sirtypeofficial.nava.settings.ReplayGainTags
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.playbackVolume
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

@OptIn(UnstableApi::class)
class NavaPlaybackService : MediaLibraryService() {
    private var mediaSession: MediaLibrarySession? = null
    private var player: ExoPlayer? = null
    private var playCount: PlayCountBridge? = null
    private var equalizer: EqualizerEffect? = null
    private var audioRunning = true
    private val latestAudio = AtomicReference(AudioSettings())
    private val latestTags = AtomicReference(ReplayGainTags())
    private val latestMeasured = AtomicReference<Double?>(null)
    private var loudness: LoudnessAudioProcessor? = null
    private var loudnessStore: LoudnessStore? = null
    private var measuringId: String? = null
    private var listenedMs = 0L
    private var lastNotedPosition = 0L
    private var loudnessCommittedFor: String? = null
    private val latestAlbum = AtomicReference<String?>(null)
    private val latestNextAlbum = AtomicReference<String?>(null)
    private val latestPreviousAlbum = AtomicReference<String?>(null)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var fadeTick: Runnable? = null
    private var sleepTick: Runnable? = null
    private var loudnessTick: Runnable? = null
    private val sleepTimer: SleepTimer by lazy { GlobalContext.get().get() }
    private val playScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val controller: PlayerController by lazy { GlobalContext.get().get<PlayerController>() }
    private var widgets: PlaybackWidgetBridge? = null

    override fun onCreate() {
        super.onCreate()
        GlobalContext.getOrNull()?.getOrNull<PlayerStartup>()?.start()
        // One ExoPlayer playlist. Crossfade off leaves Media3 gapless as it is.
        // Crossfade on ramps this player's volume. A second player is not used.
        val client = GlobalContext.getOrNull()?.getOrNull<TelegramClient>()
        val measuredProcessor = LoudnessAudioProcessor()
        loudness = measuredProcessor
        loudnessStore = GlobalContext.getOrNull()?.getOrNull<LoudnessStore>()
        val playerBuilder = ExoPlayer.Builder(this)
            .setRenderersFactory(LoudnessRenderersFactory(this, measuredProcessor))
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
        fun volumeNow(audio: AudioSettings): Float {
            val duration = exoPlayer.duration
            val durationMs = if (duration > 0L) duration else 0L
            val positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            return composeSleepVolume(
                playbackVolume(
                    settings = audio,
                    tags = latestTags.get(),
                    positionMs = positionMs,
                    durationMs = durationMs,
                    currentAlbum = latestAlbum.get(),
                    nextAlbum = latestNextAlbum.get(),
                    hasPrevious = exoPlayer.currentMediaItemIndex > 0,
                    previousAlbum = latestPreviousAlbum.get(),
                    measuredLufs = latestMeasured.get(),
                ),
                sleepTimer.fadeGain(System.currentTimeMillis(), positionMs, durationMs),
            )
        }
        fun scheduleFade(audio: AudioSettings) {
            val tick = fadeTick ?: return
            mainHandler.removeCallbacks(tick)
            if (audio.crossfadeSeconds > 0 && exoPlayer.isPlaying) {
                mainHandler.postDelayed(tick, 100)
            }
        }
        fun push(audio: AudioSettings) {
            if (!audioRunning) return
            latestAudio.set(audio)
            val positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val durationMs = exoPlayer.duration.let { if (it > 0L) it else 0L }
            applyPlaybackAudio(
                sink = sink,
                settings = audio,
                tags = latestTags.get(),
                binding = binding,
                positionMs = positionMs,
                durationMs = durationMs,
                currentAlbum = latestAlbum.get(),
                nextAlbum = latestNextAlbum.get(),
                hasPrevious = exoPlayer.currentMediaItemIndex > 0,
                previousAlbum = latestPreviousAlbum.get(),
                sleepFade = sleepTimer.fadeGain(System.currentTimeMillis(), positionMs, durationMs),
                measuredLufs = latestMeasured.get(),
            )
            effect.apply(audio)
            scheduleFade(audio)
        }
        val tick = Runnable {
            if (!audioRunning) return@Runnable
            sink.volume = volumeNow(latestAudio.get())
            scheduleFade(latestAudio.get())
        }
        fadeTick = tick
        lateinit var scheduleSleep: () -> Unit
        val sleepRunnable = Runnable {
            if (!audioRunning) return@Runnable
            val positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val durationMs = exoPlayer.duration.let { if (it > 0L) it else 0L }
            val timedFire = sleepTimer.onTick() is SleepTick.Fire
            val endFire = if (sleepTimer.endOfTrackDue(positionMs, durationMs)) {
                sleepTimer.onTrackEnded() is SleepTick.Fire
            } else {
                false
            }
            if (timedFire || endFire) exoPlayer.pause()
            push(latestAudio.get())
            scheduleSleep()
            publishSleepExtras()
        }
        sleepTick = sleepRunnable
        scheduleSleep = {
            mainHandler.removeCallbacks(sleepRunnable)
            val delayMs = sleepTimer.tickDelayMs(
                now = System.currentTimeMillis(),
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                durationMs = exoPlayer.duration.let { if (it > 0L) it else 0L },
            )
            if (delayMs != null) mainHandler.postDelayed(sleepRunnable, delayMs)
        }
        fun reloadGain() {
            val id = exoPlayer.currentMediaItem?.mediaId
            val nextIndex = exoPlayer.currentMediaItemIndex + 1
            val nextId = if (nextIndex < exoPlayer.mediaItemCount) exoPlayer.getMediaItemAt(nextIndex).mediaId else null
            val previousIndex = exoPlayer.currentMediaItemIndex - 1
            val previousId = if (previousIndex >= 0 && previousIndex < exoPlayer.mediaItemCount) exoPlayer.getMediaItemAt(previousIndex).mediaId else null
            playScope.launch {
                val dao = GlobalContext.getOrNull()?.getOrNull<LibraryDao>()
                val current = if (dao != null && id != null) dao.replayGain(id) else null
                val next = if (dao != null && nextId != null) dao.replayGain(nextId) else null
                val previous = if (dao != null && previousId != null) dao.replayGain(previousId) else null
                latestTags.set(current.toReplayGainTags())
                latestMeasured.set(storedLoudness(id))
                latestAlbum.set(current?.albumDisplay)
                latestNextAlbum.set(next?.albumDisplay)
                latestPreviousAlbum.set(previous?.albumDisplay)
                push(latestAudio.get())
            }
        }
        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                push(latestAudio.get())
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                    sleepTimer.onTrackEnded() is SleepTick.Fire
                ) {
                    exoPlayer.pause()
                }
                val natural = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
                commitLoudness(natural)
                loudness?.resetMeter()
                measuringId = mediaItem?.mediaId
                listenedMs = 0L
                lastNotedPosition = 0L
                loudnessCommittedFor = null
                reloadGain()
                widgets?.onPlaybackChanged()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    notePlayed()
                    commitLoudness(naturalEnd = true)
                }
            }

            override fun onEvents(player: Player, events: Player.Events) {
                notePlayed()
                if (listenedMs >= LOUDNESS_MIN_PLAYED_MS) commitLoudness(naturalEnd = false)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                push(latestAudio.get())
                widgets?.onPlaybackChanged()
                val tick = loudnessTick ?: return
                mainHandler.removeCallbacks(tick)
                if (isPlaying) mainHandler.post(tick)
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                push(latestAudio.get())
            }
        })
        playScope.launch {
            val settings = GlobalContext.getOrNull()?.getOrNull<SettingsRepository>() ?: return@launch
            launch { settings.audioSettings.collect { push(it) } }
            launch {
                settings.pauseOnBecomingNoisy.collect { enabled ->
                    PauseOnNoisy.enabled.set(enabled)
                    exoPlayer.setHandleAudioBecomingNoisy(enabled)
                }
            }
        }
        loudnessTick = Runnable {
            if (!audioRunning) return@Runnable
            notePlayed()
            if (listenedMs >= LOUDNESS_MIN_PLAYED_MS) commitLoudness(naturalEnd = false)
            val again = loudnessTick
            if (exoPlayer.isPlaying && again != null) mainHandler.postDelayed(again, 1_000L)
        }
        measuringId = exoPlayer.currentMediaItem?.mediaId
        reloadGain()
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

            override fun stop() {
                sleepTimer.onStop()
                super.stop()
            }
        }
        mediaSession = MediaLibrarySession.Builder(
            this,
            sessionPlayer,
            navaBrowseCallback(
                context = this,
                ownerPackage = packageName,
                sleep = sleepTimer,
                scope = playScope,
            ),
        ).setBitmapLoader(CacheBitmapLoader(TrackArtworkBitmapLoader(this)))
            .setSessionActivity(nowPlayingSessionActivity(this))
            .build()
        playScope.launch {
            sleepTimer.state.collect {
                publishSleepExtras()
                mainHandler.post {
                    if (!audioRunning) return@post
                    push(latestAudio.get())
                    scheduleSleep()
                }
            }
        }
        val notifications = DefaultMediaNotificationProvider.Builder(this).build()
        notifications.setSmallIcon(android.R.drawable.ic_media_play)
        setMediaNotificationProvider(notifications)
        widgets = PlaybackWidgetBridge(
            service = this,
            scope = playScope,
            player = { player },
        ).also { it.start() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val result = super.onStartCommand(intent, flags, startId)
        widgets?.onStartCommand(intent)
        return result
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        GlobalContext.getOrNull()?.getOrNull<PlaybackResume>()?.flush()
        val current = player
        if (current == null || !current.playWhenReady || current.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        GlobalContext.getOrNull()?.getOrNull<PlaybackResume>()?.flush()
        audioRunning = false
        notePlayed()
        commitLoudness(naturalEnd = player?.playbackState == Player.STATE_ENDED, immediate = true)
        widgets?.stop()
        widgets = null
        fadeTick?.let { mainHandler.removeCallbacks(it) }
        sleepTick?.let { mainHandler.removeCallbacks(it) }
        loudnessTick?.let { mainHandler.removeCallbacks(it) }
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

    private fun notePlayed() {
        val current = player ?: return
        val id = current.currentMediaItem?.mediaId ?: return
        if (id != measuringId) return
        val position = current.currentPosition.coerceAtLeast(0L)
        if (current.isPlaying) {
            val delta = position - lastNotedPosition
            if (delta in 1L..5_000L) listenedMs += delta
        }
        lastNotedPosition = position
    }

    private fun storedLoudness(mediaId: String?): Double? {
        if (mediaId.isNullOrEmpty()) return null
        return try {
            loudnessStore?.get(mediaId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun commitLoudness(naturalEnd: Boolean, immediate: Boolean = false) {
        val id = measuringId ?: return
        if (loudnessCommittedFor == id && !immediate) return
        val lufs = loudness?.readingForCommit()
        if (!shouldRememberLoudness(listenedMs, naturalEnd, lufs) || lufs == null) return
        loudnessCommittedFor = id
        val store = loudnessStore ?: return
        if (immediate) {
            try {
                store.remember(id, lufs)
            } catch (_: Exception) {
            }
            return
        }
        playScope.launch(Dispatchers.IO) {
            try {
                store.remember(id, lufs)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private fun publishSleepExtras() {
        val session = mediaSession ?: return
        session.setSessionExtras(sleepSessionSnapshot(sleepTimer.state.value, System.currentTimeMillis()).toBundle())
    }

    private val playerErrorListener = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            val reporter = GlobalContext.getOrNull()?.getOrNull<CrashReporter>() ?: NoopCrashReporter
            reporter.reportSanitized(ErrorArea.Player, error)
            reporter.breadcrumb(error.errorCodeName)
        }
    }
}

private fun ReplayGainRow?.toReplayGainTags(): ReplayGainTags = ReplayGainTags(
    trackGainDb = this?.trackGainDb,
    trackPeak = this?.trackPeak,
    albumGainDb = this?.albumGainDb,
    albumPeak = this?.albumPeak,
)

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
