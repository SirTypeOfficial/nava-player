// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ObserverDebounce(
    private val scope: CoroutineScope,
    private val delayMs: Long = 2_000,
    private val action: suspend () -> Unit,
) {
    private var job: Job? = null

    fun notifyChanged() {
        job?.cancel()
        job = scope.launch {
            delay(delayMs)
            action()
        }
    }

    fun cancel() {
        job?.cancel()
    }
}
