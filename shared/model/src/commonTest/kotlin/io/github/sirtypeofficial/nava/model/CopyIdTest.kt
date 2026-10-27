// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CopyIdTest {
    @Test
    fun telegramFormat() {
        assertEquals(
            "tg:device:15:99",
            CopyIds.telegram(AccountIds.device, chatId = 15, messageId = 99).value,
        )
    }

    @Test
    fun mediaStoreFormat() {
        assertEquals("ms:external:42", CopyIds.mediaStore("external", 42).value)
    }

    @Test
    fun safFormatIsLowercaseSha256() {
        val uri = "content://nava/example"
        val id = CopyIds.saf(uri).value
        assertTrue(id.startsWith("saf:"))
        assertEquals(4 + 64, id.length)
        assertEquals(id, CopyIds.saf(uri).value)
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            Sha256.hex(ByteArray(0)),
        )
    }
}
