// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.settings.AudioSettings
import io.github.sirtypeofficial.nava.settings.ReplayGainTags
import io.github.sirtypeofficial.nava.settings.clampRate
import io.github.sirtypeofficial.nava.settings.replayGainDb
import io.github.sirtypeofficial.nava.settings.replayGainVolume
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Read when the playback service is created. Media3 applies
 * [androidx.media3.exoplayer.ExoPlayer.Builder.setHandleAudioBecomingNoisy] only at build time.
 */
object PauseOnNoisy {
    val enabled = AtomicBoolean(true)
}

interface SessionEffect {
    fun attach(sessionId: Int): Boolean
    fun release()
}

class AudioEffectBinding(
    private val effect: SessionEffect,
) {
    var supported: Boolean = true
        private set
    var boundSession: Int = 0
        private set

    fun bind(sessionId: Int, enabled: Boolean): Boolean {
        if (!enabled || sessionId <= 0) {
            effect.release()
            boundSession = 0
            supported = !enabled
            return !enabled
        }
        val ok = effect.attach(sessionId)
        supported = ok
        boundSession = if (ok) sessionId else 0
        return ok
    }
}

interface PlaybackAudioSink {
    var skipSilence: Boolean
    var speed: Float
    var pitch: Float
    var volume: Float
    val sessionId: Int
}

fun applyPlaybackAudio(
    sink: PlaybackAudioSink,
    settings: AudioSettings,
    tags: ReplayGainTags,
    binding: AudioEffectBinding,
) {
    sink.skipSilence = settings.skipSilence
    sink.speed = clampRate(settings.speed)
    sink.pitch = clampRate(settings.pitch)
    val db = replayGainDb(settings.replayGain, settings.preampDb, settings.preventClipping, tags)
    sink.volume = replayGainVolume(db)
    binding.bind(sink.sessionId, settings.equalizerEnabled)
}
