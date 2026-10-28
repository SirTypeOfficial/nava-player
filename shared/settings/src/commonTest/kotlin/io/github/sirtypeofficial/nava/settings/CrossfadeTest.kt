// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CrossfadeTest {
    @Test
    fun equalPowerMeetsInTheMiddleAndEndsAtSilence() {
        val start = equalPowerCrossfade(0f)
        val mid = equalPowerCrossfade(0.5f)
        val end = equalPowerCrossfade(1f)
        assertNear(1f, start.outgoing)
        assertNear(0f, start.incoming)
        assertNear(0.7071f, mid.outgoing)
        assertNear(0.7071f, mid.incoming)
        assertNear(0f, end.outgoing)
        assertNear(1f, end.incoming)
    }

    @Test
    fun offAndSameAlbumStayAtUnity() {
        assertNear(
            1f,
            crossfadeMultiplier(0L, 10_000L, fadeMs = 0, sameAlbumNext = false, hasPrevious = true),
        )
        assertTrue(sameAlbumContinuous(" Ones ", "ones"))
        assertFalse(sameAlbumContinuous("Ones", "Twos"))
        assertFalse(sameAlbumContinuous("", "Ones"))
        assertNear(
            1f,
            crossfadeMultiplier(9_000L, 10_000L, fadeMs = 4_000, sameAlbumNext = true, hasPrevious = true),
        )
        assertNear(
            1f,
            crossfadeMultiplier(0L, 10_000L, fadeMs = 4_000, sameAlbumNext = false, hasPrevious = false),
        )
    }

    @Test
    fun tailFadesOutAndALaterHeadFadesIn() {
        assertNear(
            0.7071f,
            crossfadeMultiplier(8_000L, 10_000L, fadeMs = 4_000, sameAlbumNext = false, hasPrevious = false),
        )
        assertNear(
            0f,
            crossfadeMultiplier(0L, 10_000L, fadeMs = 4_000, sameAlbumNext = false, hasPrevious = true),
        )
        assertNear(
            1f,
            crossfadeMultiplier(5_000L, 10_000L, fadeMs = 4_000, sameAlbumNext = false, hasPrevious = true),
        )
    }

    @Test
    fun playbackVolumeMultipliesReplayGainByTheFade() {
        val quiet = AudioSettings(replayGain = ReplayGainMode.Track, crossfadeSeconds = 0)
        val tags = ReplayGainTags(trackGainDb = -6f, trackPeak = 1f)
        assertNear(0.5012f, playbackVolume(quiet, tags, 0L, 10_000L, "A", "B", hasPrevious = true))
        val faded = quiet.copy(crossfadeSeconds = 4)
        assertNear(0f, playbackVolume(faded, tags, 0L, 10_000L, "A", "B", hasPrevious = true))
        assertNear(0.5012f, playbackVolume(faded, tags, 0L, 10_000L, "A", "A", hasPrevious = true, previousAlbum = "A"))
        assertNear(1f, playbackVolume(AudioSettings(crossfadeSeconds = 6), ReplayGainTags(), 0L, 0L, null, null, false))
        assertEquals(12, clampCrossfadeSeconds(40))
        assertEquals(0, clampCrossfadeSeconds(-1))
    }
}

private fun assertNear(expected: Float, actual: Float) {
    assertTrue(abs(expected - actual) < 0.02f, "expected $expected actual $actual")
}
