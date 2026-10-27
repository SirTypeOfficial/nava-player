// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.telegram.AuthState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class TelegramLogoutCleanup(
    private val auth: Flow<AuthState>,
    private val library: LibraryRepository,
    private val favorites: FavoritesRepository,
    private val store: TelegramImportStore,
    private val onCleared: () -> Unit = {},
    private val scope: CoroutineScope,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {
    fun start() {
        scope.launch {
            var previous: AuthState? = null
            auth.collect { state ->
                val ended = state is AuthState.LoggingOut ||
                    (state is AuthState.Closed &&
                        (previous is AuthState.Ready || previous is AuthState.LoggingOut))
                previous = state
                if (ended) wipe()
            }
        }
    }

    private suspend fun wipe() {
        library.removeAllTelegram()
        library.rebuildDuplicatesNow(nowMs())
        favorites.clearTelegram()
        store.clear()
        onCleared()
    }
}
