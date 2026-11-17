// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.startup

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Debug-only timings. Release builds leave this disabled, so the calls are no-ops.
 * Logcat tag is `NavaPerf`.
 */
internal object NavaPerf {
    private var clock: () -> Long = { 0L }
    private var log: (String) -> Unit = {}
    private var enabled = false
    private var start = 0L
    private val libraryLogged = AtomicBoolean(false)

    fun enable(clock: () -> Long, log: (String) -> Unit) {
        this.clock = clock
        this.log = log
        this.enabled = true
        this.start = 0L
        libraryLogged.set(false)
    }

    fun disable() {
        enabled = false
    }

    fun markStart() {
        if (!enabled) return
        start = clock()
    }

    fun firstFrame() = emit("time-to-first-frame")

    fun libraryReady() {
        if (!enabled) return
        if (!libraryLogged.compareAndSet(false, true)) return
        emit("time-to-library-ready")
    }

    private fun emit(event: String) {
        if (!enabled) return
        log("$event ${clock() - start}ms")
    }
}
