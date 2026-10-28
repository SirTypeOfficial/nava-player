// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.tan

/**
 * Integrated loudness (ITU-R BS.1770 / EBU R128) for interleaved PCM in -1..1.
 * Two K-weighting biquads, then 400 ms blocks at 75% overlap. The absolute gate
 * is -70 LUFS and the relative gate is -10 LU. No complete block means no reading.
 */
class LoudnessMeter {
    private var sampleRate: Int = 0
    private var channels: Int = 0
    private var stage1: Array<Biquad> = emptyArray()
    private var stage2: Array<Biquad> = emptyArray()
    private var blockSize: Int = 0
    private var hop: Int = 1
    private var ring: DoubleArray = DoubleArray(0)
    private var ringPos: Int = 0
    private var filled: Int = 0
    private var blockSum: Double = 0.0
    private var totalSamples: Long = 0
    private val blockPowers = ArrayList<Double>()

    fun reset() {
        sampleRate = 0
        channels = 0
        stage1 = emptyArray()
        stage2 = emptyArray()
        blockSize = 0
        hop = 1
        clearWindow()
        blockPowers.clear()
    }

    /** Drop filter memory and the open block. Completed blocks stay, including across a seek. */
    fun resetPartial() {
        for (filter in stage1) filter.reset()
        for (filter in stage2) filter.reset()
        val size = blockSize
        ring = if (size > 0) DoubleArray(size) else DoubleArray(0)
        ringPos = 0
        filled = 0
        blockSum = 0.0
        totalSamples = 0
    }

    fun addInterleaved(samples: FloatArray, channels: Int, sampleRate: Int, length: Int = samples.size) {
        if (channels <= 0 || sampleRate <= 0) return
        val count = length.coerceIn(0, samples.size)
        val frames = count / channels
        if (frames <= 0) return
        ensure(sampleRate, channels)
        var index = 0
        for (frame in 0 until frames) {
            var power = 0.0
            for (channel in 0 until channels) {
                val raw = samples[index + channel].toDouble()
                val x = if (raw.isNaN()) 0.0 else raw
                val y = stage2[channel].process(stage1[channel].process(x))
                power += channelWeight(channel, channels) * y * y
            }
            pushPower(power)
            index += channels
        }
    }

    fun integratedLufs(): Double? {
        if (blockPowers.isEmpty()) return null
        val absolute = ArrayList<Double>(blockPowers.size)
        for (power in blockPowers) {
            if (power > 0.0 && loudnessOf(power) > ABSOLUTE_GATE_LUFS) absolute.add(power)
        }
        if (absolute.isEmpty()) return null
        val relativeCut = loudnessOf(mean(absolute)) - RELATIVE_GATE_LU
        var sum = 0.0
        var kept = 0
        for (power in absolute) {
            if (loudnessOf(power) > relativeCut) {
                sum += power
                kept++
            }
        }
        if (kept == 0) return null
        return loudnessOf(sum / kept)
    }

    private fun ensure(rate: Int, count: Int) {
        if (rate == sampleRate && count == channels && blockSize > 0) return
        sampleRate = rate
        channels = count
        val first = kWeightingStage1(rate)
        val second = kWeightingStage2(rate)
        stage1 = Array(count) { Biquad(first) }
        stage2 = Array(count) { Biquad(second) }
        blockSize = (rate * BLOCK_MS) / 1_000
        if (blockSize < 1) blockSize = 1
        hop = (blockSize / 4).coerceAtLeast(1)
        clearWindow()
    }

    private fun clearWindow() {
        ring = if (blockSize > 0) DoubleArray(blockSize) else DoubleArray(0)
        ringPos = 0
        filled = 0
        blockSum = 0.0
        totalSamples = 0
    }

    private fun pushPower(power: Double) {
        if (filled < blockSize) {
            ring[ringPos] = power
            blockSum += power
            filled++
        } else {
            blockSum -= ring[ringPos]
            ring[ringPos] = power
            blockSum += power
        }
        ringPos++
        if (ringPos == blockSize) ringPos = 0
        totalSamples++
        if (totalSamples >= blockSize && (totalSamples - blockSize) % hop == 0L) {
            blockPowers.add(blockSum / blockSize)
        }
    }

    private class Biquad(private val coeffs: BiquadCoeffs) {
        private var z1 = 0.0
        private var z2 = 0.0

        fun reset() {
            z1 = 0.0
            z2 = 0.0
        }

        fun process(x: Double): Double {
            val y = coeffs.b0 * x + z1
            z1 = coeffs.b1 * x - coeffs.a1 * y + z2
            z2 = coeffs.b2 * x - coeffs.a2 * y
            return y
        }
    }
}

internal data class BiquadCoeffs(
    val b0: Double,
    val b1: Double,
    val b2: Double,
    val a1: Double,
    val a2: Double,
)

/** High shelf from BS.1770-4, normalised so a0 is 1. */
internal fun kWeightingStage1(sampleRate: Int): BiquadCoeffs {
    val k = tan(PI * 1681.974450955533 / sampleRate)
    val q = 0.7071752369554196
    val vh = 10.0.pow(3.999843853973347 / 20.0)
    val vb = vh.pow(0.4996667741545416)
    val a0 = 1.0 + k / q + k * k
    return BiquadCoeffs(
        b0 = (vh + vb * k / q + k * k) / a0,
        b1 = 2.0 * (k * k - vh) / a0,
        b2 = (vh - vb * k / q + k * k) / a0,
        a1 = 2.0 * (k * k - 1.0) / a0,
        a2 = (1.0 - k / q + k * k) / a0,
    )
}

/**
 * High pass from BS.1770-4. The numerator stays 1, -2, 1; only the
 * denominator is divided by a0, matching the published 48 kHz table.
 */
internal fun kWeightingStage2(sampleRate: Int): BiquadCoeffs {
    val k = tan(PI * 38.13547087602444 / sampleRate)
    val q = 0.5003270373238773
    val a0 = 1.0 + k / q + k * k
    return BiquadCoeffs(
        b0 = 1.0,
        b1 = -2.0,
        b2 = 1.0,
        a1 = 2.0 * (k * k - 1.0) / a0,
        a2 = (1.0 - k / q + k * k) / a0,
    )
}

private fun channelWeight(channel: Int, channels: Int): Double {
    if (channels <= 2) return 1.0
    return when (channel) {
        3 -> 0.0
        4, 5 -> 1.41
        else -> 1.0
    }
}

private fun loudnessOf(meanSquare: Double): Double {
    if (meanSquare <= 0.0) return Double.NEGATIVE_INFINITY
    return -0.691 + 10.0 * log10(meanSquare)
}

private fun mean(values: List<Double>): Double {
    var sum = 0.0
    for (value in values) sum += value
    return sum / values.size
}

private const val BLOCK_MS = 400
private const val ABSOLUTE_GATE_LUFS = -70.0
private const val RELATIVE_GATE_LU = 10.0
