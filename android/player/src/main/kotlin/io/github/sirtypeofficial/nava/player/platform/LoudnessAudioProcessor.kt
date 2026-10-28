// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.sirtypeofficial.nava.player.platform

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import io.github.sirtypeofficial.nava.player.LoudnessMeter
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Measures the current item and passes samples through. One instance per player.
 * Flush keeps completed blocks so a seek does not throw away the reading.
 * [resetMeter] clears it when the item changes.
 */
@OptIn(UnstableApi::class)
class LoudnessAudioProcessor : BaseAudioProcessor() {
    private val meter = LoudnessMeter()
    private val lock = Any()
    private var encoding: Int = C.ENCODING_INVALID
    private var channelCount: Int = 0
    private var sampleRate: Int = 0
    private var scratch = FloatArray(0)

    fun readingForCommit(): Double? = synchronized(lock) { meter.integratedLufs() }

    fun resetMeter() = synchronized(lock) { meter.reset() }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val nextEncoding = inputAudioFormat.encoding
        if ((nextEncoding != C.ENCODING_PCM_16BIT && nextEncoding != C.ENCODING_PCM_FLOAT) ||
            inputAudioFormat.channelCount <= 0 ||
            inputAudioFormat.sampleRate <= 0
        ) {
            encoding = C.ENCODING_INVALID
            channelCount = 0
            sampleRate = 0
            return AudioProcessor.AudioFormat.NOT_SET
        }
        encoding = nextEncoding
        channelCount = inputAudioFormat.channelCount
        sampleRate = inputAudioFormat.sampleRate
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        inputBuffer.order(ByteOrder.nativeOrder())
        measure(inputBuffer, inputBuffer.position(), remaining)
        val output = replaceOutputBuffer(remaining)
        if (output === inputBuffer) {
            output.position(0)
            output.limit(remaining)
            return
        }
        output.put(inputBuffer)
        output.flip()
    }

    override fun onFlush() {
        synchronized(lock) { meter.resetPartial() }
    }

    override fun onReset() {
        synchronized(lock) { meter.reset() }
        scratch = FloatArray(0)
    }

    private fun measure(buffer: ByteBuffer, start: Int, length: Int) {
        val channels = channelCount
        val rate = sampleRate
        if (channels <= 0 || rate <= 0) return
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val frameBytes = bytesPerSample * channels
        val frames = length / frameBytes
        if (frames <= 0) return
        val count = frames * channels
        if (scratch.size < count) scratch = FloatArray(count)
        var position = start
        var index = 0
        if (encoding == C.ENCODING_PCM_FLOAT) {
            repeat(count) {
                scratch[index++] = buffer.getFloat(position)
                position += 4
            }
        } else {
            repeat(count) {
                scratch[index++] = buffer.getShort(position) / 32768f
                position += 2
            }
        }
        synchronized(lock) {
            meter.addInterleaved(scratch, channels, rate, count)
        }
    }
}

@OptIn(UnstableApi::class)
class LoudnessRenderersFactory(
    context: Context,
    private val loudness: AudioProcessor,
) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParameters: Boolean,
    ): AudioSink = DefaultAudioSink.Builder(context)
        .setAudioProcessors(arrayOf(loudness))
        .setEnableFloatOutput(enableFloatOutput)
        .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParameters)
        .build()
}
