// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LoudnessGainTest {
    @Test
    fun clampsUntaggedOnlyAndStaysOffWhenDisabled() {
        val quiet = -40.0
        val hot = -5.0
        assertEquals(0f, replayGainDb(ReplayGainMode.Off, 0f, false, ReplayGainTags(), quiet, true))
        assertEquals(0f, replayGainDb(ReplayGainMode.Track, 0f, false, ReplayGainTags(), quiet, false))
        assertEquals(0f, replayGainDb(ReplayGainMode.Track, 3f, true, ReplayGainTags(), null, true))
        assertEquals(6f, untaggedLoudnessGainDb(quiet, true))
        assertEquals(-12f, untaggedLoudnessGainDb(hot, true))
        assertEquals(null, untaggedLoudnessGainDb(quiet, false))
        assertNear(6f, replayGainDb(ReplayGainMode.Track, 0f, false, ReplayGainTags(), quiet, true))
        assertNear(0f, replayGainDb(ReplayGainMode.Track, 0f, true, ReplayGainTags(), quiet, true))
        assertNear(-12f, replayGainDb(ReplayGainMode.Album, 0f, true, ReplayGainTags(), hot, true))
        assertNear(0f, replayGainDb(ReplayGainMode.Track, -6f, true, ReplayGainTags(), quiet, true))
        assertNear(-4f, replayGainDb(ReplayGainMode.Track, -6f, true, ReplayGainTags(), -20.0, true))
        assertNear(
            -5f,
            replayGainDb(
                ReplayGainMode.Track,
                0f,
                false,
                ReplayGainTags(trackGainDb = -5f),
                quiet,
                true,
            ),
        )
        assertNear(
            0f,
            replayGainDb(
                ReplayGainMode.Track,
                0f,
                true,
                ReplayGainTags(trackGainDb = 6f, trackPeak = 1f),
                quiet,
                true,
            ),
        )
        val settings = AudioSettings(replayGain = ReplayGainMode.Track, normalizeUntagged = true)
        val boosted = playbackVolume(settings, ReplayGainTags(), 0L, 0L, null, null, false, measuredLufs = quiet)
        assertEquals(1f, boosted)
        val cut = playbackVolume(settings, ReplayGainTags(), 0L, 0L, null, null, false, measuredLufs = hot)
        assertTrue(abs(cut - replayGainVolume(-12f)) < 0.02f)
        val ignored = playbackVolume(
            settings.copy(normalizeUntagged = false),
            ReplayGainTags(),
            0L,
            0L,
            null,
            null,
            false,
            measuredLufs = quiet,
        )
        assertEquals(1f, ignored)
    }
}

private fun assertNear(expected: Float, actual: Float) {
    assertTrue(abs(expected - actual) < 0.05f, "expected $expected actual $actual")
}
