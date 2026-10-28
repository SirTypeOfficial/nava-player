// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SleepTimerMode { Off, Timed, EndOfTrack }

data class SleepTimerState(
    val mode: SleepTimerMode = SleepTimerMode.Off,
    val deadlineEpochMs: Long? = null,
    val fade: Boolean = false,
)

sealed interface SleepTick {
    data object Hold : SleepTick
    data class Fade(val remainingMs: Long) : SleepTick
    data object Fire : SleepTick
}

enum class SleepAction { Start, Extend, Cancel }

data class SleepSessionSnapshot(
    val mode: String,
    val fade: Boolean,
    val deadlineEpochMs: Long?,
    val remainingMs: Long?,
)

const val SLEEP_FADE_WINDOW_MS = 30_000L
const val SLEEP_EXTEND_MS = 5L * 60_000L
const val SLEEP_END_SLACK_MS = 250L
const val SLEEP_MIN_MINUTES = 1
const val SLEEP_MAX_MINUTES = 360
val SLEEP_PRESET_MINUTES = listOf(5, 10, 15, 30, 45, 60, 90)

const val SLEEP_ACTION_START = "io.github.sirtypeofficial.nava.SLEEP_START"
const val SLEEP_ACTION_EXTEND = "io.github.sirtypeofficial.nava.SLEEP_EXTEND"
const val SLEEP_ACTION_CANCEL = "io.github.sirtypeofficial.nava.SLEEP_CANCEL"
const val SLEEP_EXTRA_MINUTES = "minutes"
const val SLEEP_EXTRA_END = "end_of_track"
const val SLEEP_EXTRA_FADE = "fade"
const val SLEEP_EXTRA_MODE = "mode"
const val SLEEP_EXTRA_DEADLINE = "deadline"
const val SLEEP_EXTRA_REMAINING = "remaining"

fun sleepAction(token: String): SleepAction? = when (token) {
    SLEEP_ACTION_START -> SleepAction.Start
    SLEEP_ACTION_EXTEND -> SleepAction.Extend
    SLEEP_ACTION_CANCEL -> SleepAction.Cancel
    else -> null
}

fun parseSleepMinutes(raw: String): Int? {
    val value = raw.trim().toIntOrNull() ?: return null
    return value.takeIf { it in SLEEP_MIN_MINUTES..SLEEP_MAX_MINUTES }
}

/**
 * Linear gain from 1 at the start of the window to 0 at the deadline.
 * A disabled fade, or time still outside the window, stays at 1.
 */
fun sleepFadeGain(remainingMs: Long, fade: Boolean, windowMs: Long = SLEEP_FADE_WINDOW_MS): Float {
    if (!fade || windowMs <= 0L || remainingMs >= windowMs) return 1f
    if (remainingMs <= 0L) return 0f
    return remainingMs.toFloat() / windowMs.toFloat()
}

/** ReplayGain and crossfade volume, then the sleep ramp. Result stays in 0..1. */
fun composeSleepVolume(playback: Float, fadeGain: Float): Float =
    (playback.coerceIn(0f, 1f) * fadeGain.coerceIn(0f, 1f)).coerceIn(0f, 1f)

fun SleepTimerMode.sessionKey(): String = when (this) {
    SleepTimerMode.Off -> "off"
    SleepTimerMode.Timed -> "timed"
    SleepTimerMode.EndOfTrack -> "end_of_track"
}

fun sleepSessionSnapshot(state: SleepTimerState, now: Long): SleepSessionSnapshot {
    val remaining = if (state.mode == SleepTimerMode.Timed && state.deadlineEpochMs != null) {
        (state.deadlineEpochMs - now).coerceAtLeast(0L)
    } else {
        null
    }
    return SleepSessionSnapshot(
        mode = state.mode.sessionKey(),
        fade = state.fade,
        deadlineEpochMs = state.deadlineEpochMs,
        remainingMs = remaining,
    )
}

fun applySleepAction(
    action: SleepAction,
    timer: SleepTimer,
    minutes: Int = 0,
    endOfTrack: Boolean = false,
    fade: Boolean = false,
): Boolean = when (action) {
    SleepAction.Extend -> {
        timer.extend()
        true
    }
    SleepAction.Cancel -> {
        timer.cancel()
        true
    }
    SleepAction.Start -> if (endOfTrack) {
        timer.startEndOfTrack(fade)
        true
    } else {
        timer.startMinutes(minutes, fade)
    }
}

/**
 * Armed sleep timer. [clock] is milliseconds. Tests pass a fake clock.
 * The playback service is the only caller of [onTick].
 */
class SleepTimer(
    private val clock: () -> Long,
) {
    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    fun startMinutes(minutes: Int, fade: Boolean): Boolean {
        if (minutes !in SLEEP_MIN_MINUTES..SLEEP_MAX_MINUTES) return false
        _state.value = SleepTimerState(
            mode = SleepTimerMode.Timed,
            deadlineEpochMs = clock() + minutes * 60_000L,
            fade = fade,
        )
        return true
    }

    fun startEndOfTrack(fade: Boolean) {
        _state.value = SleepTimerState(mode = SleepTimerMode.EndOfTrack, deadlineEpochMs = null, fade = fade)
    }

    fun setFade(enabled: Boolean) {
        val current = _state.value
        if (current.mode == SleepTimerMode.Off) return
        _state.value = current.copy(fade = enabled)
    }

    fun extend() {
        val current = _state.value
        when (current.mode) {
            SleepTimerMode.Off -> Unit
            SleepTimerMode.Timed -> {
                val deadline = current.deadlineEpochMs ?: return
                _state.value = current.copy(deadlineEpochMs = deadline + SLEEP_EXTEND_MS)
            }
            SleepTimerMode.EndOfTrack -> _state.value = SleepTimerState(
                mode = SleepTimerMode.Timed,
                deadlineEpochMs = clock() + SLEEP_EXTEND_MS,
                fade = current.fade,
            )
        }
    }

    fun cancel() {
        _state.value = SleepTimerState()
    }

    fun onTick(now: Long = clock()): SleepTick {
        val current = _state.value
        if (current.mode != SleepTimerMode.Timed) return SleepTick.Hold
        val deadline = current.deadlineEpochMs ?: return SleepTick.Hold
        val remaining = deadline - now
        if (remaining <= 0L) {
            _state.value = SleepTimerState()
            return SleepTick.Fire
        }
        if (current.fade && remaining <= SLEEP_FADE_WINDOW_MS) return SleepTick.Fade(remaining)
        return SleepTick.Hold
    }

    /** End of this playthrough. Repeat One still fires; the caller pauses instead of looping. */
    fun onTrackEnded(): SleepTick {
        if (_state.value.mode != SleepTimerMode.EndOfTrack) return SleepTick.Hold
        _state.value = SleepTimerState()
        return SleepTick.Fire
    }

    fun endOfTrackDue(positionMs: Long, durationMs: Long): Boolean {
        if (_state.value.mode != SleepTimerMode.EndOfTrack) return false
        if (durationMs <= 0L || positionMs < 0L) return false
        return positionMs >= durationMs - SLEEP_END_SLACK_MS
    }

    fun fadeGain(now: Long = clock(), positionMs: Long = 0L, durationMs: Long = 0L): Float {
        val current = _state.value
        if (!current.fade || current.mode == SleepTimerMode.Off) return 1f
        val remaining = when (current.mode) {
            SleepTimerMode.Off -> return 1f
            SleepTimerMode.Timed -> {
                val deadline = current.deadlineEpochMs ?: return 1f
                deadline - now
            }
            SleepTimerMode.EndOfTrack -> {
                if (durationMs <= 0L) return 1f
                durationMs - positionMs
            }
        }
        return sleepFadeGain(remaining, fade = true)
    }

    fun tickDelayMs(now: Long, positionMs: Long, durationMs: Long): Long? {
        val snap = _state.value
        return when (snap.mode) {
            SleepTimerMode.Off -> null
            SleepTimerMode.Timed -> {
                val deadline = snap.deadlineEpochMs ?: return 1_000L
                val remaining = deadline - now
                if (snap.fade && remaining <= SLEEP_FADE_WINDOW_MS) 100L else 1_000L
            }
            SleepTimerMode.EndOfTrack -> {
                val remaining = if (durationMs > 0L) durationMs - positionMs else SLEEP_FADE_WINDOW_MS + 1
                if (remaining <= SLEEP_FADE_WINDOW_MS) 100L else 250L
            }
        }
    }
}
