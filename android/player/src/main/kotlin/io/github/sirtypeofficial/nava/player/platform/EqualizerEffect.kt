// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.media.audiofx.Equalizer
import io.github.sirtypeofficial.nava.settings.AudioSettings
import io.github.sirtypeofficial.nava.settings.EqualizerCatalog

class EqualizerEffect(
    private val status: EqualizerStatus,
) : SessionEffect {
    private var effect: Equalizer? = null
    private var session: Int = 0

    override fun attach(sessionId: Int): Boolean {
        if (sessionId <= 0) {
            release()
            status.support.value = EqualizerSupport.Missing
            return false
        }
        return try {
            if (effect == null || session != sessionId) {
                releaseEffect()
                effect = Equalizer(0, sessionId)
                session = sessionId
            }
            val eq = effect ?: return false
            val names = (0 until eq.numberOfPresets.toInt()).map { eq.getPresetName(it.toShort()) }
            val range = eq.bandLevelRange
            status.support.value = EqualizerSupport.Ready
            status.presets.value = names
            status.bandCount.value = eq.numberOfBands.toInt()
            status.levelMin.value = range[0].toInt()
            status.levelMax.value = range[1].toInt()
            true
        } catch (_: RuntimeException) {
            release()
            status.support.value = EqualizerSupport.Missing
            false
        }
    }

    fun apply(settings: AudioSettings) {
        val eq = effect ?: return
        try {
            eq.enabled = settings.equalizerEnabled
            if (!settings.equalizerEnabled) return
            val names = status.presets.value
            if (settings.equalizerBands.isEmpty() && names.isNotEmpty() && settings.equalizerPreset >= 0) {
                eq.usePreset(settings.equalizerPreset.coerceIn(0, names.lastIndex).toShort())
                return
            }
            val min = status.levelMin.value
            val max = status.levelMax.value
            val bands = eq.numberOfBands.toInt()
            settings.equalizerBands.forEachIndexed { index, level ->
                if (index < bands) {
                    eq.setBandLevel(index.toShort(), level.coerceIn(min, max).toShort())
                }
            }
        } catch (_: RuntimeException) {
            release()
            status.support.value = EqualizerSupport.Missing
        }
    }

    override fun release() {
        releaseEffect()
        session = 0
    }

    private fun releaseEffect() {
        try {
            effect?.release()
        } catch (_: RuntimeException) {
            // Already released or the device rejected the effect.
        }
        effect = null
    }
}

/** Session 0 queries the output mix so presets can show before playback. Released immediately. */
fun probeEqualizer(sessionId: Int = 0): EqualizerCatalog? {
    return try {
        val eq = Equalizer(0, sessionId)
        try {
            val names = (0 until eq.numberOfPresets.toInt()).map { eq.getPresetName(it.toShort()) }
            val range = eq.bandLevelRange
            EqualizerCatalog(
                presets = names,
                bandCount = eq.numberOfBands.toInt(),
                levelMin = range[0].toInt(),
                levelMax = range[1].toInt(),
            )
        } finally {
            eq.release()
        }
    } catch (_: RuntimeException) {
        null
    } catch (_: LinkageError) {
        null
    }
}
