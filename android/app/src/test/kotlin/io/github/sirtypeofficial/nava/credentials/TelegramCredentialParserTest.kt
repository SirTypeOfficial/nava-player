// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.credentials

import org.junit.Assert.assertEquals
import org.junit.Test

class TelegramCredentialParserTest {
    @Test
    fun emptyAndMissingBecomePlaceholders() {
        val missing = TelegramCredentialParser.parse(null, null, null)
        assertEquals(0, missing.apiId)
        assertEquals("", missing.apiHash)

        val empty = TelegramCredentialParser.parse(
            "telegram.apiId=\ntelegram.apiHash=\n",
            null,
            null,
        )
        assertEquals(0, empty.apiId)
        assertEquals("", empty.apiHash)
    }

    @Test
    fun explicitPlaceholderStaysPlaceholder() {
        val parsed = TelegramCredentialParser.parse(
            "telegram.apiId=0\ntelegram.apiHash=\n",
            " ",
            " ",
        )
        assertEquals(0, parsed.apiId)
        assertEquals("", parsed.apiHash)
    }

    @Test
    fun sampleValueMapsThrough() {
        val hash = "a".repeat(32)
        val parsed = TelegramCredentialParser.parse(
            "telegram.apiId=1\ntelegram.apiHash=$hash\n",
            null,
            null,
        )
        assertEquals(1, parsed.apiId)
        assertEquals(hash, parsed.apiHash)
    }
}
