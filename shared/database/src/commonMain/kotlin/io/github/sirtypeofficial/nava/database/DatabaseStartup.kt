// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Opens startup work on [io]. Callers must not invoke [open] themselves on the main thread.
 */
class DatabaseStartup(
    private val io: CoroutineDispatcher,
    private val open: suspend () -> Unit,
) {
    fun warmUp(scope: CoroutineScope) {
        scope.launch(io) { open() }
    }
}
