// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CredentialPrefillTest {
    @Test
    fun releaseIgnoresDebugValuesWhenTheStoreIsEmpty() {
        val selected = CredentialPrefill.select(
            stored = null,
            debugApiId = 1,
            debugApiHash = "debug-hash",
            allowDebugPrefill = false,
        )
        assertNull(selected)
    }

    @Test
    fun storedCredentialsWinOverDebugPrefill() {
        val stored = TelegramCredentials(apiId = 2, apiHash = "stored")
        val selected = CredentialPrefill.select(
            stored = stored,
            debugApiId = 1,
            debugApiHash = "debug-hash",
            allowDebugPrefill = true,
        )
        assertEquals(stored, selected)
    }

    @Test
    fun debugPrefillFillsAnEmptyStore() {
        val selected = CredentialPrefill.select(
            stored = null,
            debugApiId = 1,
            debugApiHash = "debug-hash",
            allowDebugPrefill = true,
        )
        assertEquals(TelegramCredentials(1, "debug-hash"), selected)
    }

    @Test
    fun placeholderDebugValuesStayEmpty() {
        val selected = CredentialPrefill.select(
            stored = TelegramCredentials(0, ""),
            debugApiId = 0,
            debugApiHash = "",
            allowDebugPrefill = true,
        )
        assertNull(selected)
    }
}
