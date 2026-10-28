// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReplayGainScanTest {
    @Test
    fun parsesGainAndPeakAndToleratesCaseWhitespaceAndMissing() {
        val tags = replayGainTagsFromBytes(
            "REPLAYGAIN_TRACK_GAIN=-6.54 dB\nREPLAYGAIN_TRACK_PEAK=0.89123\nREPLAYGAIN_ALBUM_GAIN = -7,25 dB\n".encodeToByteArray(),
        )
        assertNear(-6.54f, tags.trackGainDb)
        assertNear(0.89123f, tags.trackPeak)
        assertNear(-7.25f, tags.albumGainDb)
        assertNull(tags.albumPeak)

        val messy = replayGainTagsFromBytes(
            "replaygain_track_gain :  +1.5db".encodeToByteArray(),
        )
        assertNear(1.5f, messy.trackGainDb)
        assertNull(messy.trackPeak)

        val missing = replayGainTagsFromBytes("REPLAYGAIN_TRACK_GAIN\nnope".encodeToByteArray())
        assertNull(missing.trackGainDb)
        assertEquals(ReplayGainTags(), replayGainTagsFromBytes(byteArrayOf()))
    }

    @Test
    fun readsId3NullSeparatorAndUtf16() {
        val id3 = "REPLAYGAIN_TRACK_GAIN\u0000-3.25 dB".encodeToByteArray()
        assertNear(-3.25f, replayGainTagsFromBytes(id3).trackGainDb)
        val utf16 = "REPLAYGAIN_ALBUM_PEAK=1.0".toByteArray(Charsets.UTF_16LE)
        assertNear(1f, replayGainTagsFromBytes(utf16).albumPeak)
    }
}

private fun assertNear(expected: Float, actual: Float?) {
    assertTrue(actual != null && abs(expected - actual) < 0.001f, "expected $expected actual $actual")
}
