// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Acceptance test for item n3 (0.8.4): the playback-resume snapshot read the MediaController position from a
 * background thread, media3 threw "wrong thread", the error was swallowed and playback-resume.txt was never written.
 * Reads that need the main thread must hop onto it, and must never hang if it is busy.
 */
class MainThreadReadTest {
    @Test
    fun runsInlineWhenAlreadyOnMainThread() {
        val caller = Thread.currentThread()
        val ran = AtomicReference<Thread>()
        val value = readOnMainThread(onMain = true, post = { error("must not post") }, fallback = { -1L }) {
            ran.set(Thread.currentThread())
            42L
        }
        assertEquals(42L, value)
        assertEquals(caller, ran.get())
    }

    @Test
    fun hopsToTheMainThreadWhenCalledFromAnotherThread() {
        val main = Executors.newSingleThreadExecutor()
        try {
            val ran = AtomicReference<Thread>()
            val caller = Thread.currentThread()
            val value = readOnMainThread(onMain = false, post = { main.execute(it) }, fallback = { -1L }) {
                ran.set(Thread.currentThread())
                7L
            }
            assertEquals(7L, value)
            assertNotEquals(caller, ran.get())
        } finally {
            main.shutdownNow()
        }
    }

    @Test
    fun fallsBackWhenTheMainThreadNeverRuns() {
        val started = System.currentTimeMillis()
        val value = readOnMainThread(onMain = false, post = { }, fallback = { 5L }, timeoutMs = 100L) { 9L }
        assertEquals(5L, value)
        assertTrue(System.currentTimeMillis() - started < 3_000L)
    }

    @Test
    fun fallsBackWhenTheReadThrows() {
        val value = readOnMainThread(onMain = false, post = { it.run() }, fallback = { 3L }) { error("boom") }
        assertEquals(3L, value)
    }
}

