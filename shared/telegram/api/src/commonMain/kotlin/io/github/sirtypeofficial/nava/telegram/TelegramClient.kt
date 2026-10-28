// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface TelegramClient {
    val authState: StateFlow<AuthState>

    /** Opens the native client. No-op until the first Telegram use, or a stored session at startup. */
    suspend fun ensureStarted() {}

    suspend fun setCredentials(apiId: Int, apiHash: String)

    suspend fun submitPhone(phone: String)

    suspend fun submitCode(code: String)

    suspend fun submitPassword(password: String)

    suspend fun logOut()

    suspend fun chats(): List<TelegramChat>

    suspend fun audioMessages(chatId: Long, fromMessageId: Long, limit: Int): List<TelegramAudio>

    suspend fun downloadedPrefixSize(fileId: Int, offset: Long): Long

    /** Path when TDLib already has the whole file. Empty means a download is still required. */
    suspend fun completedLocalPath(fileId: Int): String? = null

    fun downloadFile(fileId: Int, priority: Int, offset: Long, limit: Long): Flow<DownloadProgress>
}
