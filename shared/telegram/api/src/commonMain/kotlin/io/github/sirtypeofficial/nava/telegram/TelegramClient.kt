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

    /** `requestQrCodeAuthentication` with no other user ids. No-op for a client that cannot sign in. */
    suspend fun requestQrCodeAuthentication() {}

    suspend fun submitCode(code: String)

    suspend fun submitPassword(password: String)

    suspend fun logOut()

    suspend fun chats(): List<TelegramChat>

    /** Loads the chat and opens it so a later search is not "Chat not found". */
    suspend fun prepareChat(chatId: Long) {}

    /** Pairs with [prepareChat]. A no-op client ignores it. */
    suspend fun releaseChat(chatId: Long) {}

    suspend fun audioMessages(chatId: Long, fromMessageId: Long, limit: Int): List<TelegramAudio>

    /**
     * One search page. The default walks [audioMessages] and treats a non-empty page as continuing
     * from its oldest id. A real client fills [TelegramAudioPage.totalCount] and [TelegramAudioPage.nextFromMessageId].
     */
    suspend fun audioPage(chatId: Long, fromMessageId: Long, limit: Int): TelegramAudioPage {
        val messages = audioMessages(chatId, fromMessageId, limit)
        val oldest = messages.minOfOrNull { it.messageId } ?: 0L
        return TelegramAudioPage(
            messages = messages,
            totalCount = -1,
            nextFromMessageId = if (messages.isEmpty()) 0L else oldest,
        )
    }

    suspend fun downloadedPrefixSize(fileId: Int, offset: Long): Long

    /** Path when TDLib already has the whole file. Empty means a download is still required. */
    suspend fun completedLocalPath(fileId: Int): String? = null

    fun downloadFile(fileId: Int, priority: Int, offset: Long, limit: Long): Flow<DownloadProgress>
}
