// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CredentialPrefillTest {
    @Test
    fun disabledPrefillIgnoresBuildValues() {
        val selected = CredentialPrefill.select(
            stored = null,
            buildApiId = 1,
            buildApiHash = "debug-hash",
            allowBuildPrefill = false,
        )
        assertNull(selected)
    }

    @Test
    fun storedCredentialsWinOverBuildKeys() {
        val stored = TelegramCredentials(apiId = 2, apiHash = "stored")
        val selected = CredentialPrefill.select(
            stored = stored,
            buildApiId = 1,
            buildApiHash = "debug-hash",
            allowBuildPrefill = true,
        )
        assertEquals(stored, selected)
    }

    @Test
    fun buildKeysFillAnEmptyStore() {
        val selected = CredentialPrefill.select(
            stored = null,
            buildApiId = 1,
            buildApiHash = "debug-hash",
            allowBuildPrefill = true,
        )
        assertEquals(TelegramCredentials(1, "debug-hash"), selected)
    }

    @Test
    fun placeholderBuildValuesStayEmpty() {
        val selected = CredentialPrefill.select(
            stored = TelegramCredentials(0, ""),
            buildApiId = 0,
            buildApiHash = "",
            allowBuildPrefill = true,
        )
        assertNull(selected)
    }

    @Test
    fun hasBuildKeysNeedsBothValues() {
        assertEquals(true, CredentialPrefill.hasBuildKeys(12345, "abc"))
        assertEquals(false, CredentialPrefill.hasBuildKeys(0, "abc"))
        assertEquals(false, CredentialPrefill.hasBuildKeys(12345, " "))
    }
}