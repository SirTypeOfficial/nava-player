// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.settings.AudioSettings
import io.github.sirtypeofficial.nava.settings.ReplayGainMode
import io.github.sirtypeofficial.nava.settings.ReplayGainTags
import io.github.sirtypeofficial.nava.settings.clampRate
import io.github.sirtypeofficial.nava.settings.playbackVolume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackSettingsWiringTest {

    @Test
    fun skipSilence_trueWritesToSink() {
        val sink = WiringSink(sessionId = 1)
        val binding = AudioEffectBinding(WiringEffect())
        val settings = AudioSettings(skipSilence = true)
        applyPlaybackAudio(sink, settings, ReplayGainTags(), binding)
        assertTrue(sink.skipSilence)
    }

    @Test
    fun skipSilence_falseWritesToSink() {
        val sink = WiringSink(sessionId = 1)
        val binding = AudioEffectBinding(WiringEffect())
        val settings = AudioSettings(skipSilence = false)
        applyPlaybackAudio(sink, settings, ReplayGainTags(), binding)
        assertFalse(sink.skipSilence)
    }

    @Test
    fun speedAndPitch_areClampedAndWritten() {
        val sink = WiringSink(sessionId = 1)
        val binding = AudioEffectBinding(WiringEffect())
        val settings = AudioSettings(speed = 1.5f, pitch = 0.8f)
        applyPlaybackAudio(sink, settings, ReplayGainTags(), binding)
        assertEquals(clampRate(1.5f), sink.speed, 0.001f)
        assertEquals(clampRate(0.8f), sink.pitch, 0.001f)
    }

    @Test
    fun replayGainOff_ignoresTags() {
        val sink = WiringSink(sessionId = 1)
        val binding = AudioEffectBinding(WiringEffect())
        val settingsOff = AudioSettings(replayGain = ReplayGainMode.Off)
        val settingsWithTags = AudioSettings(replayGain = ReplayGainMode.Off)
        val tags = ReplayGainTags(trackGainDb = -6f)
        applyPlaybackAudio(sink, settingsOff, ReplayGainTags(), binding)
        val volumeOff = sink.volume
        applyPlaybackAudio(sink, settingsWithTags, tags, binding)
        assertEquals(volumeOff, sink.volume, 0.001f)
    }

    @Test
    fun replayGainTrack_appliesTrackGain() {
        val sink = WiringSink(sessionId = 1)
        val binding = AudioEffectBinding(WiringEffect())
        val settingsOff = AudioSettings(replayGain = ReplayGainMode.Off)
        val settingsTrack = AudioSettings(replayGain = ReplayGainMode.Track)
        val tags = ReplayGainTags(trackGainDb = -6f, trackPeak = 1f)
        applyPlaybackAudio(sink, settingsOff, tags, binding)
        val volumeOff = sink.volume
        applyPlaybackAudio(sink, settingsTrack, tags, binding)
        assertTrue(sink.volume < volumeOff)
    }

    @Test
    fun replayGainAlbum_usesAlbumGain() {
        val sink = WiringSink(sessionId = 1)
        val binding = AudioEffectBinding(WiringEffect())
        val settingsTrack = AudioSettings(replayGain = ReplayGainMode.Track)
        val settingsAlbum = AudioSettings(replayGain = ReplayGainMode.Album)
        // trackGainDb = 0f, albumGainDb = -9f
        val tags = ReplayGainTags(trackGainDb = 0f, trackPeak = 1f, albumGainDb = -9f, albumPeak = 1f)
        applyPlaybackAudio(sink, settingsTrack, tags, binding)
        val volumeTrack = sink.volume
        applyPlaybackAudio(sink, settingsAlbum, tags, binding)
        assertTrue(sink.volume < volumeTrack)
    }

    @Test
    fun preamp_increasesVolumeInTrackMode() {
        val sink = WiringSink(sessionId = 1)
        val binding = AudioEffectBinding(WiringEffect())
        val settingsPreamp0 = AudioSettings(replayGain = ReplayGainMode.Track, preampDb = 0f)
        val settingsPreamp6 = AudioSettings(replayGain = ReplayGainMode.Track, preampDb = 6f)
        val tags = ReplayGainTags(trackGainDb = -12f, trackPeak = 1f)
        applyPlaybackAudio(sink, settingsPreamp0, tags, binding)
        val volumePreamp0 = sink.volume
        applyPlaybackAudio(sink, settingsPreamp6, tags, binding)
        assertTrue(sink.volume > volumePreamp0)
    }

    @Test
    fun preventClipping_limitsVolumeWhenPeakKnown() {
        val sink = WiringSink(sessionId = 1)
        val binding = AudioEffectBinding(WiringEffect())
        val settingsPrevent = AudioSettings(
            replayGain = ReplayGainMode.Track,
            preventClipping = true,
        )
        val settingsNoPrevent = AudioSettings(
            replayGain = ReplayGainMode.Track,
            preventClipping = false,
        )
        // trackGainDb = +6f, trackPeak = 1f
        val tags = ReplayGainTags(trackGainDb = 6f, trackPeak = 1f)
        applyPlaybackAudio(sink, settingsNoPrevent, tags, binding)
        val volumeNoPrevent = sink.volume
        applyPlaybackAudio(sink, settingsPrevent, tags, binding)
        assertTrue(sink.volume <= 1f)
        assertTrue(sink.volume <= volumeNoPrevent)
    }

    @Test
    fun normalizeUntagged_lowersVolumeForLoudTrack() {
        val sink = WiringSink(sessionId = 1)
        val binding = AudioEffectBinding(WiringEffect())
        val settingsNormalize = AudioSettings(
            replayGain = ReplayGainMode.Track,
            normalizeUntagged = true,
        )
        val settingsNoNormalize = AudioSettings(
            replayGain = ReplayGainMode.Track,
            normalizeUntagged = false,
        )
        // Empty tags, measuredLufs = -8.0 (loud)
        val tags = ReplayGainTags()
        applyPlaybackAudio(sink, settingsNoNormalize, tags, binding, measuredLufs = -8.0)
        val volumeNoNormalize = sink.volume
        applyPlaybackAudio(sink, settingsNormalize, tags, binding, measuredLufs = -8.0)
        assertTrue(sink.volume < volumeNoNormalize)
    }

    @Test
    fun crossfade_appliesHeadFadeWhenAlbumChanges() {
        val sink = WiringSink(sessionId = 1)
        val binding = AudioEffectBinding(WiringEffect())
        val settingsCrossfade = AudioSettings(
            replayGain = ReplayGainMode.Track,
            crossfadeSeconds = 4,
        )
        val settingsNoCrossfade = AudioSettings(
            replayGain = ReplayGainMode.Track,
            crossfadeSeconds = 0,
        )
        val tags = ReplayGainTags(trackGainDb = -6f, trackPeak = 1f)
        // positionMs = 0, durationMs = 10_000, hasPrevious = true, currentAlbum "A", previousAlbum "B"
        applyPlaybackAudio(
            sink = sink,
            settings = settingsNoCrossfade,
            tags = tags,
            binding = binding,
            positionMs = 0L,
            durationMs = 10_000L,
            currentAlbum = "A",
            previousAlbum = "B",
            hasPrevious = true,
        )
        val volumeNoCrossfade = sink.volume
        applyPlaybackAudio(
            sink = sink,
            settings = settingsCrossfade,
            tags = tags,
            binding = binding,
            positionMs = 0L,
            durationMs = 10_000L,
            currentAlbum = "A",
            previousAlbum = "B",
            hasPrevious = true,
        )
        assertTrue(sink.volume < volumeNoCrossfade)
    }

    @Test
    fun equalizer_enabledAttachesEffectToSession() {
        val effect = WiringEffect()
        val binding = AudioEffectBinding(effect)
        val sink = WiringSink(sessionId = 7)
        val settingsOn = AudioSettings(equalizerEnabled = true)
        val settingsOff = AudioSettings(equalizerEnabled = false)
        applyPlaybackAudio(sink, settingsOn, ReplayGainTags(), binding)
        assertEquals(7, effect.session)
        assertFalse(effect.released)
        applyPlaybackAudio(sink, settingsOff, ReplayGainTags(), binding)
        assertTrue(effect.released)
        assertEquals(0, effect.session)
    }

    private class WiringEffect : SessionEffect {
        var session: Int = 0
        var ok: Boolean = true
        var released: Boolean = false

        override fun attach(sessionId: Int): Boolean {
            session = sessionId
            released = false
            return ok
        }

        override fun release() {
            released = true
            session = 0
        }
    }

    private class WiringSink(override val sessionId: Int) : PlaybackAudioSink {
        override var skipSilence: Boolean = false
        override var speed: Float = 1f
        override var pitch: Float = 1f
        override var volume: Float = 1f
    }
}