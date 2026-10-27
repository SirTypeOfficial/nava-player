// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram.platform

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import io.github.sirtypeofficial.nava.telegram.TelegramCredentials
import java.io.File
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * AES-256-GCM ciphertext in `noBackupFilesDir/secure/telegram-credentials.bin`.
 * The key lives in AndroidKeyStore and is not exported.
 */
class TelegramCredentialStore(context: Context) {
    private val file = File(context.noBackupFilesDir, "secure/telegram-credentials.bin")
    private val lock = Any()

    fun save(apiId: Int, apiHash: String) {
        synchronized(lock) {
            val databaseKey = read()?.databaseKey ?: AesGcm.randomKeyBytes()
            write(apiId, apiHash, databaseKey)
        }
    }

    fun hasCredentials(): Boolean = load() != null

    fun load(): TelegramCredentials? {
        synchronized(lock) {
            val decoded = read() ?: return null
            if (decoded.apiId == 0 || decoded.apiHash.isEmpty()) return null
            return TelegramCredentials(decoded.apiId, decoded.apiHash)
        }
    }

    fun clear() {
        synchronized(lock) {
            file.delete()
        }
    }

    internal fun databaseKey(): ByteArray {
        synchronized(lock) {
            read()?.let { return it.databaseKey }
            if (file.isFile) error("credential file unreadable")
            val key = AesGcm.randomKeyBytes()
            write(apiId = 0, apiHash = "", databaseKey = key)
            return key
        }
    }

    private fun read(): DecodedCredentials? {
        if (!file.isFile) return null
        return try {
            CredentialPayload.decode(AesGcm.decrypt(secretKey(), file.readBytes()))
        } catch (error: GeneralSecurityException) {
            Log.w(TAG, "credential decrypt: ${error.javaClass.simpleName}")
            null
        }
    }

    private fun write(apiId: Int, apiHash: String, databaseKey: ByteArray) {
        file.parentFile?.mkdirs()
        val plain = CredentialPayload.encode(apiId, apiHash, databaseKey)
        file.writeBytes(AesGcm.encrypt(secretKey(), plain))
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private companion object {
        const val TAG = "NavaTelegram"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "nava.telegram.credentials"
    }
}
