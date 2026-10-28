// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LoudnessMeterTest {
    @Test
    fun published48kCoefficientsMatchTheItuTable() {
        val shelf = kWeightingStage1(48_000)
        assertNear(1.53512485958697, shelf.b0)
        assertNear(-2.69169618940638, shelf.b1)
        assertNear(1.19839281085285, shelf.b2)
        assertNear(-1.69065929318241, shelf.a1)
        assertNear(0.73248077421585, shelf.a2)
        val highPass = kWeightingStage2(48_000)
        assertNear(1.0, highPass.b0)
        assertNear(-2.0, highPass.b1)
        assertNear(1.0, highPass.b2)
        assertNear(-1.99004745483398, highPass.a1)
        assertNear(0.99007225036621, highPass.a2)
    }

    @Test
    fun stereoSineAtMinus20dBfsReadsAboutMinus20Lufs() {
        val meter = LoudnessMeter()
        meter.addInterleaved(stereoSine(seconds = 5.0, amplitude = 0.1f), channels = 2, sampleRate = 48_000)
        val lufs = meter.integratedLufs()
        assertNotNull(lufs)
        // BS.1770-4 sums both channels. A sine of amplitude A has mean square A^2/2
        // per channel, so the power sum is A^2. Loudness is -0.691 + 20*log10(A)
        // before K-weighting. At 997 Hz the K-filter is about +0.691 dB, which
        // cancels that offset. Amplitude 0.1 is -20 dBFS peak, so the reading is
        // about -20.0 LUFS. The sine's -3.01 dB crest factor is already inside
        // the mean square; subtracting it again would land near -23 and is not
        // the stereo sum.
        assertTrue(abs(lufs - (-20.0)) < 0.5, "expected about -20.0 LUFS, was $lufs")
    }

    @Test
    fun silenceHasNoGatedBlock() {
        val meter = LoudnessMeter()
        assertNull(meter.integratedLufs())
        meter.addInterleaved(FloatArray(48_000 * 2), channels = 2, sampleRate = 48_000)
        assertNull(meter.integratedLufs())
        val brief = LoudnessMeter()
        brief.addInterleaved(stereoSine(seconds = 0.1, amplitude = 0.1f), channels = 2, sampleRate = 48_000)
        assertNull(brief.integratedLufs())
    }

    @Test
    fun gatingDropsASilentHalf() {
        val tone = LoudnessMeter()
        val toneSamples = stereoSine(seconds = 2.0, amplitude = 0.1f)
        tone.addInterleaved(toneSamples, channels = 2, sampleRate = 48_000)
        val toneLufs = tone.integratedLufs()
        assertNotNull(toneLufs)

        val half = LoudnessMeter()
        val mixed = FloatArray(toneSamples.size * 2)
        toneSamples.copyInto(mixed)
        half.addInterleaved(mixed, channels = 2, sampleRate = 48_000)
        val mixedLufs = half.integratedLufs()
        assertNotNull(mixedLufs)
        assertTrue(abs(mixedLufs - toneLufs) < 0.5, "silent half changed loudness from $toneLufs to $mixedLufs")
    }
}

private fun stereoSine(seconds: Double, amplitude: Float): FloatArray {
    val frames = (seconds * 48_000).toInt()
    val out = FloatArray(frames * 2)
    var index = 0
    for (n in 0 until frames) {
        val sample = (amplitude * sin(2.0 * PI * 997.0 * n / 48_000.0)).toFloat()
        out[index++] = sample
        out[index++] = sample
    }
    return out
}

private fun assertNear(expected: Double, actual: Double) {
    assertTrue(abs(expected - actual) < 1e-9, "expected $expected actual $actual")
}
