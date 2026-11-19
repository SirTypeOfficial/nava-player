// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

/**
 * Runs [read] on the main thread and returns its result. media3's MediaController only answers on its application
 * (main) thread; the resume snapshot is written from a background thread, where the controller throws and the old
 * code silently skipped the write. Returns [fallback] when the main thread does not answer within [timeoutMs] or
 * the read throws, so a busy main thread can never hang the caller.
 */
internal fun <T> readOnMainThread(
    onMain: Boolean,
    post: (Runnable) -> Unit,
    fallback: () -> T,
    timeoutMs: Long = 500L,
    read: () -> T,
): T {
    if (onMain) return try { read() } catch (_: RuntimeException) { fallback() }
    val task = FutureTask<T> { read() }
    post(task)
    return try {
        task.get(timeoutMs, TimeUnit.MILLISECONDS)
    } catch (_: Exception) {
        task.cancel(false)
        fallback()
    }
}
