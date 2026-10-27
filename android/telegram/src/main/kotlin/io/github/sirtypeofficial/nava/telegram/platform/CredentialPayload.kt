// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram.platform

internal data class DecodedCredentials(
    val apiId: Int,
    val apiHash: String,
    val databaseKey: ByteArray,
)

internal object CredentialPayload {
    private val magic = byteArrayOf('N'.code.toByte(), 'V'.code.toByte(), 'C'.code.toByte(), '1'.code.toByte())
    private const val KEY_LENGTH = 32

    fun encode(apiId: Int, apiHash: String, databaseKey: ByteArray): ByteArray {
        require(databaseKey.size == KEY_LENGTH)
        val hash = apiHash.encodeToByteArray()
        require(hash.size <= 0xFFFF)
        val out = ByteArray(4 + 4 + 2 + hash.size + KEY_LENGTH)
        magic.copyInto(out, 0)
        writeInt(out, 4, apiId)
        out[8] = (hash.size ushr 8).toByte()
        out[9] = (hash.size and 0xFF).toByte()
        hash.copyInto(out, 10)
        databaseKey.copyInto(out, 10 + hash.size)
        return out
    }

    fun decode(bytes: ByteArray): DecodedCredentials? {
        if (bytes.size < 4 + 4 + 2 + KEY_LENGTH) return null
        if (!bytes.copyOfRange(0, 4).contentEquals(magic)) return null
        val apiId = readInt(bytes, 4)
        val hashLength = ((bytes[8].toInt() and 0xFF) shl 8) or (bytes[9].toInt() and 0xFF)
        if (bytes.size != 10 + hashLength + KEY_LENGTH) return null
        val hash = bytes.copyOfRange(10, 10 + hashLength).decodeToString()
        val key = bytes.copyOfRange(10 + hashLength, bytes.size)
        return DecodedCredentials(apiId, hash, key)
    }

    private fun writeInt(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value ushr 24).toByte()
        target[offset + 1] = (value ushr 16).toByte()
        target[offset + 2] = (value ushr 8).toByte()
        target[offset + 3] = value.toByte()
    }

    private fun readInt(source: ByteArray, offset: Int): Int =
        ((source[offset].toInt() and 0xFF) shl 24) or
            ((source[offset + 1].toInt() and 0xFF) shl 16) or
            ((source[offset + 2].toInt() and 0xFF) shl 8) or
            (source[offset + 3].toInt() and 0xFF)
}
