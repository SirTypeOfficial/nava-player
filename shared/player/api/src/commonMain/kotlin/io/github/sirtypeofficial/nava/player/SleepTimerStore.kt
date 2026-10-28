// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

/**
 * Armed timer kept across process death. [deadlineEpochMs] is wall-clock epoch millis
 * for [SleepTimerMode.Timed]. [mediaId] is the track an end-of-track timer applies to.
 */
data class ArmedSleep(
    val mode: SleepTimerMode,
    val deadlineEpochMs: Long?,
    val fade: Boolean,
    val mediaId: String?,
)

interface SleepTimerStore {
    fun read(): ArmedSleep?
    fun write(armed: ArmedSleep?)
}

data class SleepRestore(
    val armed: ArmedSleep?,
    val startPlayback: Boolean,
)

/**
 * [currentMediaId] is the item that would be restored. A past duration deadline
 * drops the timer and skips playback. End-of-track is kept only when that item matches.
 */
fun planSleepRestore(saved: ArmedSleep?, now: Long, currentMediaId: String?): SleepRestore {
    if (saved == null || saved.mode == SleepTimerMode.Off) {
        return SleepRestore(armed = null, startPlayback = true)
    }
    return when (saved.mode) {
        SleepTimerMode.Off -> SleepRestore(armed = null, startPlayback = true)
        SleepTimerMode.Timed -> {
            val deadline = saved.deadlineEpochMs
            if (deadline == null || deadline <= now) {
                SleepRestore(armed = null, startPlayback = false)
            } else {
                SleepRestore(
                    armed = saved.copy(mode = SleepTimerMode.Timed, mediaId = null),
                    startPlayback = true,
                )
            }
        }
        SleepTimerMode.EndOfTrack -> {
            val id = saved.mediaId
            if (id != null && id == currentMediaId) {
                SleepRestore(armed = saved.copy(deadlineEpochMs = null), startPlayback = true)
            } else {
                SleepRestore(armed = null, startPlayback = true)
            }
        }
    }
}

object SleepTimerCodec {
    fun encode(armed: ArmedSleep): String {
        val mode = when (armed.mode) {
            SleepTimerMode.Timed -> "timed"
            SleepTimerMode.EndOfTrack -> "end"
            SleepTimerMode.Off -> return ""
        }
        val deadline = armed.deadlineEpochMs?.toString() ?: "-"
        val fade = if (armed.fade) "1" else "0"
        val media = armed.mediaId?.replace("\n", "").orEmpty().ifEmpty { "-" }
        return "1\n$mode\n$deadline\n$fade\n$media\n"
    }

    fun decode(raw: String): ArmedSleep? {
        if (raw.isBlank()) return null
        val parts = raw.split('\n')
        if (parts.firstOrNull() != "1") return null
        val mode = when (parts.getOrNull(1)) {
            "timed" -> SleepTimerMode.Timed
            "end" -> SleepTimerMode.EndOfTrack
            else -> return null
        }
        val deadlineRaw = parts.getOrNull(2) ?: return null
        val deadline = if (deadlineRaw == "-") null else deadlineRaw.toLongOrNull() ?: return null
        val fade = when (parts.getOrNull(3)) {
            "1" -> true
            "0" -> false
            else -> return null
        }
        val mediaRaw = parts.getOrNull(4).orEmpty()
        val mediaId = mediaRaw.takeIf { it.isNotEmpty() && it != "-" }
        return when (mode) {
            SleepTimerMode.Timed -> {
                if (deadline == null) return null
                ArmedSleep(mode, deadline, fade, null)
            }
            SleepTimerMode.EndOfTrack -> ArmedSleep(mode, null, fade, mediaId)
            SleepTimerMode.Off -> null
        }
    }
}
