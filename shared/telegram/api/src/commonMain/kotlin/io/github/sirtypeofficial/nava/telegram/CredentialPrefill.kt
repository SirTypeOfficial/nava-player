// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

object CredentialPrefill {
    /**
     * Stored credentials win. Debug prefill is used only when [allowDebugPrefill] is true
     * and the store is empty. Release builds pass `allowDebugPrefill = false`.
     */
    fun select(
        stored: TelegramCredentials?,
        debugApiId: Int,
        debugApiHash: String,
        allowDebugPrefill: Boolean,
    ): TelegramCredentials? {
        if (stored != null && stored.apiId != 0 && stored.apiHash.isNotEmpty()) return stored
        if (allowDebugPrefill && debugApiId != 0 && debugApiHash.isNotEmpty()) {
            return TelegramCredentials(debugApiId, debugApiHash)
        }
        return null
    }
}
