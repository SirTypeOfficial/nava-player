// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.startup

import kotlinx.coroutines.CompletableDeferred
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Opens when the first activity frame has been drawn. Cold-start scans wait on [awaitDrawn]
 * so a large library scan does not start during the first frame.
 */
class FirstFrameGate {
    private val drawn = CompletableDeferred<Unit>()

    fun markDrawn() {
        drawn.complete(Unit)
    }

    suspend fun awaitDrawn() {
        drawn.await()
    }
}

fun firstFrameModule(): Module = module {
    single { FirstFrameGate() }
}
