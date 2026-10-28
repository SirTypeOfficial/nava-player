// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.settings.AudioSettings
import io.github.sirtypeofficial.nava.settings.ReplayGainMode
import io.github.sirtypeofficial.nava.settings.ReplayGainTags
import io.github.sirtypeofficial.nava.settings.replayGainVolume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioEffectBindingTest {
    @Test
    fun sessionIdIsForwardedAndAMissingEffectDisables() {
        val fake = FakeEffect()
        val binding = AudioEffectBinding(fake)
        assertTrue(binding.bind(7, true))
        assertEquals(7, fake.session)
        assertEquals(7, binding.boundSession)
        assertTrue(binding.supported)

        fake.ok = false
        assertFalse(binding.bind(8, true))
        assertFalse(binding.supported)
        assertEquals(0, binding.boundSession)
    }

    @Test
    fun playbackMappingAppliesGainSilenceAndSpeed() {
        val sink = FakeSink(sessionId = 4)
        val fake = FakeEffect()
        val binding = AudioEffectBinding(fake)
        applyPlaybackAudio(
            sink = sink,
            settings = AudioSettings(
                replayGain = ReplayGainMode.Track,
                preampDb = 0f,
                preventClipping = true,
                equalizerEnabled = true,
                skipSilence = true,
                speed = 1.5f,
                pitch = 0.5f,
            ),
            tags = ReplayGainTags(trackGainDb = -6f, trackPeak = 1f),
            binding = binding,
        )
        assertTrue(sink.skipSilence)
        assertEquals(1.5f, sink.speed, 0.001f)
        assertEquals(0.5f, sink.pitch, 0.001f)
        assertEquals(0.501f, sink.volume, 0.01f)
        assertEquals(4, fake.session)
    }

    @Test
    fun crossfadeOffKeepsReplayGainAndADifferentAlbumFadesTheHead() {
        val sink = FakeSink(sessionId = 1)
        val binding = AudioEffectBinding(FakeEffect())
        val settings = AudioSettings(
            replayGain = ReplayGainMode.Track,
            crossfadeSeconds = 4,
        )
        val tags = ReplayGainTags(trackGainDb = -6f, trackPeak = 1f)
        applyPlaybackAudio(
            sink = sink,
            settings = settings,
            tags = tags,
            binding = binding,
            positionMs = 0L,
            durationMs = 10_000L,
            currentAlbum = "Ones",
            nextAlbum = "Ones",
            hasPrevious = true,
            previousAlbum = "Ones",
        )
        assertEquals(0.501f, sink.volume, 0.02f)
        applyPlaybackAudio(
            sink = sink,
            settings = settings,
            tags = tags,
            binding = binding,
            positionMs = 0L,
            durationMs = 10_000L,
            currentAlbum = "Ones",
            nextAlbum = "Twos",
            hasPrevious = true,
        )
        assertEquals(0f, sink.volume, 0.02f)
        applyPlaybackAudio(
            sink = sink,
            settings = AudioSettings(replayGain = ReplayGainMode.Track),
            tags = tags,
            binding = binding,
            sleepFade = 0.5f,
        )
        assertEquals(0.2506f, sink.volume, 0.02f)
    }

    @Test
    fun untaggedMeasurementLowersVolumeAndATagWins() {
        val sink = FakeSink(sessionId = 1)
        val binding = AudioEffectBinding(FakeEffect())
        val settings = AudioSettings(replayGain = ReplayGainMode.Track)
        applyPlaybackAudio(
            sink = sink,
            settings = settings,
            tags = ReplayGainTags(),
            binding = binding,
            measuredLufs = -5.0,
        )
        assertEquals(replayGainVolume(-12f), sink.volume, 0.02f)
        applyPlaybackAudio(
            sink = sink,
            settings = settings,
            tags = ReplayGainTags(trackGainDb = -6f, trackPeak = 1f),
            binding = binding,
            measuredLufs = -5.0,
        )
        assertEquals(0.501f, sink.volume, 0.02f)
        applyPlaybackAudio(
            sink = sink,
            settings = settings.copy(normalizeUntagged = false),
            tags = ReplayGainTags(),
            binding = binding,
            measuredLufs = -5.0,
        )
        assertEquals(1f, sink.volume, 0.001f)
    }
}

private class FakeEffect : SessionEffect {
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

private class FakeSink(override val sessionId: Int) : PlaybackAudioSink {
    override var skipSilence: Boolean = false
    override var speed: Float = 1f
    override var pitch: Float = 1f
    override var volume: Float = 1f
}
