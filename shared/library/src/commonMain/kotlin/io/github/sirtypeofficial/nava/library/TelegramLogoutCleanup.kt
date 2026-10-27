// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.telegram.AuthErrorType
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
    private val hadSession: suspend () -> Boolean = { false },
    private val setHadSession: suspend (Boolean) -> Unit = {},
    private val credentialsStored: suspend () -> Boolean = { true },
) {
    fun start() {
        scope.launch {
            var had = hadSession()
            auth.collect { state ->
                if (state is AuthState.Ready) {
                    if (!had) {
                        had = true
                        setHadSession(true)
                    }
                    return@collect
                }
                if (!shouldWipe(state, had, credentialsStored())) return@collect
                wipe()
                had = false
                setHadSession(false)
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

    private fun shouldWipe(state: AuthState, had: Boolean, credentials: Boolean): Boolean {
        if (!had) return false
        return when (state) {
            AuthState.LoggingOut, AuthState.Closed, AuthState.WaitPhone -> true
            AuthState.NeedsCredentials -> !credentials
            is AuthState.Error -> state.type == AuthErrorType.InvalidCredentials
            else -> false
        }
    }
}
