// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram.platform

import io.github.sirtypeofficial.nava.telegram.AuthState
import io.github.sirtypeofficial.nava.telegram.DownloadProgress
import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import io.github.sirtypeofficial.nava.telegram.TelegramChat
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

class UnavailableTelegramClient : TelegramClient {
    override val authState: StateFlow<AuthState> = MutableStateFlow(AuthState.Unavailable)

    override suspend fun setCredentials(apiId: Int, apiHash: String) = Unit

    override suspend fun submitPhone(phone: String) = Unit

    override suspend fun submitCode(code: String) = Unit

    override suspend fun submitPassword(password: String) = Unit

    override suspend fun logOut() = Unit

    override suspend fun chats(): List<TelegramChat> = emptyList()

    override suspend fun audioMessages(chatId: Long, fromMessageId: Long, limit: Int): List<TelegramAudio> =
        emptyList()

    override suspend fun downloadedPrefixSize(fileId: Int, offset: Long): Long = 0L

    override fun downloadFile(fileId: Int, priority: Int, offset: Long, limit: Long): Flow<DownloadProgress> =
        emptyFlow()
}
