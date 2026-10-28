// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SleepTimerTest {
    @Test
    fun startExtendCancelAndClock() {
        var now = 0L
        val timer = SleepTimer(clock = { now })
        assertFalse(timer.startMinutes(0, fade = false))
        assertFalse(timer.startMinutes(361, fade = false))
        assertEquals(SleepTimerMode.Off, timer.state.value.mode)
        assertTrue(timer.onTick() is SleepTick.Hold)

        assertTrue(timer.startMinutes(15, fade = true))
        assertEquals(15 * 60_000L, timer.state.value.deadlineEpochMs)
        now = 15 * 60_000L - 60_000L
        assertTrue(timer.onTick() is SleepTick.Hold)
        now = 15 * 60_000L - 10_000L
        assertEquals(SleepTick.Fade(10_000L), timer.onTick())
        timer.extend()
        assertEquals(20 * 60_000L, timer.state.value.deadlineEpochMs)
        now = 20 * 60_000L
        assertTrue(timer.onTick() is SleepTick.Fire)
        assertEquals(SleepTimerMode.Off, timer.state.value.mode)
        assertEquals(1f, timer.fadeGain())
        assertTrue(timer.onTick(now + 5_000L) is SleepTick.Hold)

        timer.startMinutes(5, fade = false)
        timer.cancel()
        now = 5 * 60_000L
        assertTrue(timer.onTick() is SleepTick.Hold)
        assertEquals(SleepTimerMode.Off, timer.state.value.mode)
        timer.extend()
        assertEquals(SleepTimerMode.Off, timer.state.value.mode)
    }

    @Test
    fun endOfTrackFiresOnceAndExtendBecomesTimed() {
        var now = 4_000L
        val timer = SleepTimer(clock = { now })
        timer.startEndOfTrack(fade = true)
        assertTrue(timer.onTick(99_000L) is SleepTick.Hold)
        assertFalse(timer.endOfTrackDue(0L, 100_000L))
        assertFalse(timer.endOfTrackDue(99_000L, 100_000L))
        assertTrue(timer.endOfTrackDue(99_750L, 100_000L))
        assertTrue(timer.onTrackEnded() is SleepTick.Fire)
        assertTrue(timer.onTrackEnded() is SleepTick.Hold)
        assertEquals(1f, timer.fadeGain())

        timer.startEndOfTrack(fade = true)
        timer.extend()
        assertEquals(SleepTimerMode.Timed, timer.state.value.mode)
        assertEquals(now + SLEEP_EXTEND_MS, timer.state.value.deadlineEpochMs)
        assertTrue(timer.state.value.fade)
    }

    @Test
    fun fadeCurveAndVolumeCompose() {
        var now = 0L
        val timer = SleepTimer(clock = { now })
        timer.startMinutes(1, fade = true)
        val deadline = 60_000L
        now = deadline - 30_001L
        assertTrue(timer.onTick() is SleepTick.Hold)
        assertEquals(1f, timer.fadeGain())
        now = deadline - SLEEP_FADE_WINDOW_MS
        val atWindow = timer.onTick()
        assertTrue(atWindow is SleepTick.Fade)
        assertEquals(SLEEP_FADE_WINDOW_MS, (atWindow as SleepTick.Fade).remainingMs)
        assertEquals(1f, timer.fadeGain())
        now = deadline - 15_000L
        assertEquals(0.5f, timer.fadeGain())
        now = deadline
        assertEquals(0f, timer.fadeGain())
        assertEquals(0.25f, composeSleepVolume(0.5f, 0.5f))
        assertEquals(0f, composeSleepVolume(0.8f, 0f))
        assertEquals(0.8f, composeSleepVolume(0.8f, 2f))

        timer.cancel()
        now = 0L
        timer.startMinutes(1, fade = false)
        now = 50_000L
        assertTrue(timer.onTick() is SleepTick.Hold)
        assertEquals(1f, timer.fadeGain())
        timer.setFade(true)
        assertTrue(timer.state.value.fade)
        timer.cancel()
        timer.setFade(true)
        assertEquals(SleepTimerMode.Off, timer.state.value.mode)
    }

    @Test
    fun endOfTrackFadeUsesPosition() {
        val timer = SleepTimer(clock = { 0L })
        timer.startEndOfTrack(fade = true)
        assertEquals(1f, timer.fadeGain(positionMs = 70_000L, durationMs = 100_000L))
        assertEquals(0.5f, timer.fadeGain(positionMs = 85_000L, durationMs = 100_000L))
        assertEquals(0f, timer.fadeGain(positionMs = 100_000L, durationMs = 100_000L))
        timer.setFade(false)
        assertEquals(1f, timer.fadeGain(positionMs = 100_000L, durationMs = 100_000L))
        assertEquals(100L, timer.tickDelayMs(0L, 80_000L, 100_000L))
        timer.cancel()
        assertNull(timer.tickDelayMs(0L, 0L, 0L))
    }

    @Test
    fun commandsMinutesAndSessionSnapshot() {
        val timer = SleepTimer(clock = { 1_000L })
        assertNull(parseSleepMinutes(""))
        assertNull(parseSleepMinutes("0"))
        assertNull(parseSleepMinutes("361"))
        assertEquals(12, parseSleepMinutes(" 12 "))
        assertEquals(SleepAction.Start, sleepAction(SLEEP_ACTION_START))
        assertNull(sleepAction("other"))
        assertFalse(
            applySleepAction(SleepAction.Start, timer, minutes = 0, fade = true),
        )
        assertEquals(SleepTimerMode.Off, timer.state.value.mode)
        assertTrue(applySleepAction(SleepAction.Start, timer, minutes = 10, fade = true))
        val snap = sleepSessionSnapshot(timer.state.value, now = 1_000L)
        assertEquals("timed", snap.mode)
        assertEquals(1_000L + 10 * 60_000L, snap.deadlineEpochMs)
        assertEquals(10 * 60_000L, snap.remainingMs)
        assertTrue(snap.fade)
        assertTrue(applySleepAction(SleepAction.Cancel, timer))
        assertEquals("off", sleepSessionSnapshot(timer.state.value, 0L).mode)
        assertTrue(applySleepAction(SleepAction.Start, timer, endOfTrack = true, fade = false))
        val end = sleepSessionSnapshot(timer.state.value, 5_000L)
        assertEquals("end_of_track", end.mode)
        assertNull(end.remainingMs)
        assertNull(end.deadlineEpochMs)
        assertEquals(250L, timer.tickDelayMs(0L, 0L, 180_000L))
        assertTrue(timer.startMinutes(30, fade = false))
        assertEquals(1_000L, timer.tickDelayMs(0L, 0L, 0L))
    }

    @Test
    fun persistOnArmExtendCancelFireAndStop() {
        var now = 0L
        val saved = mutableListOf<ArmedSleep?>()
        val timer = SleepTimer(clock = { now }, persist = { saved += it })
        assertTrue(timer.startMinutes(5, fade = true))
        val armed = saved.last()
        assertEquals(ArmedSleep(SleepTimerMode.Timed, 5 * 60_000L, true, null), armed)
        assertEquals(armed, SleepTimerCodec.decode(SleepTimerCodec.encode(armed!!)))
        timer.extend()
        assertEquals(5 * 60_000L + SLEEP_EXTEND_MS, saved.last()?.deadlineEpochMs)
        timer.cancel()
        assertNull(saved.last())
        assertTrue(timer.startMinutes(1, fade = false))
        now = saved.last()?.deadlineEpochMs ?: error("deadline")
        assertTrue(timer.onTick() is SleepTick.Fire)
        assertNull(saved.last())
        assertEquals(SleepTimerMode.Off, timer.state.value.mode)
        timer.startEndOfTrack(fade = false, mediaId = "track")
        assertEquals("track", saved.last()?.mediaId)
        assertTrue(timer.onTrackEnded() is SleepTick.Fire)
        assertNull(saved.last())
        timer.startEndOfTrack(fade = true, mediaId = "track")
        timer.onStop()
        assertNull(saved.last())
        assertEquals(SleepTimerMode.Off, timer.state.value.mode)
    }

    @Test
    fun restoreKeepsRemainingTimeAndDropsExpiredOrMismatched() {
        val deadline = 100_000L
        val timed = ArmedSleep(SleepTimerMode.Timed, deadline, fade = true, mediaId = null)
        val future = planSleepRestore(timed, now = deadline - 10_000L, currentMediaId = "other")
        assertTrue(future.startPlayback)
        assertEquals(deadline, future.armed?.deadlineEpochMs)
        var now = deadline - 10_000L
        val timer = SleepTimer(clock = { now })
        timer.restore(future.armed!!)
        assertEquals(deadline, timer.state.value.deadlineEpochMs)
        assertEquals(sleepFadeGain(10_000L, fade = true), timer.fadeGain())
        val expired = planSleepRestore(timed, now = deadline, currentMediaId = null)
        assertFalse(expired.startPlayback)
        assertNull(expired.armed)
        val end = ArmedSleep(SleepTimerMode.EndOfTrack, null, fade = false, mediaId = "track-a")
        val mismatch = planSleepRestore(end, now = 0L, currentMediaId = "track-b")
        assertTrue(mismatch.startPlayback)
        assertNull(mismatch.armed)
        val match = planSleepRestore(end, now = 0L, currentMediaId = "track-a")
        assertEquals("track-a", match.armed?.mediaId)
        assertTrue(match.startPlayback)
        assertEquals(end, SleepTimerCodec.decode(SleepTimerCodec.encode(end)))
    }
}
