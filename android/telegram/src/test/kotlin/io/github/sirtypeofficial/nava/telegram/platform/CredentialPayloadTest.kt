// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram.platform

import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CredentialPayloadTest {
    @Test
    fun roundTripKeepsIdHashAndDatabaseKey() {
        val key = ByteArray(32) { index -> index.toByte() }
        val encoded = CredentialPayload.encode(apiId = 42, apiHash = "hash", databaseKey = key)
        val decoded = CredentialPayload.decode(encoded)
        assertEquals(42, decoded?.apiId)
        assertEquals("hash", decoded?.apiHash)
        assertArrayEquals(key, decoded?.databaseKey)
    }

    @Test
    fun rejectsATruncatedBlob() {
        assertNull(CredentialPayload.decode(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun aesGcmRoundTrip() {
        val secret: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val plain = CredentialPayload.encode(7, "abc", ByteArray(32) { 3 })
        val sealed = AesGcm.encrypt(secret, plain)
        val opened = AesGcm.decrypt(secret, sealed)
        assertArrayEquals(plain, opened)
        assertEquals(12 + plain.size + 16, sealed.size)
    }
}
