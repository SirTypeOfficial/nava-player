// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

/**
 * One tiny hook every module can call for the owner's Debug log (Settings > Debug log).
 * The app sets [sink] at start-up. Only for errors and the few targeted diagnostics listed in the 0.8.5 backlog;
 * never call it once per indexed or played song. Never throws.
 */
object NavaDiagnostics {
    @Volatile
    var sink: ((level: Char, code: String, message: String) -> Unit)? = null

    fun error(code: String, message: String) = emit('E', code, message)

    fun warn(code: String, message: String) = emit('W', code, message)

    private fun emit(level: Char, code: String, message: String) {
        val target = sink ?: return
        try {
            target(level, code, message)
        } catch (_: Throwable) {
            // diagnostics must never break playback or indexing
        }
    }
}
