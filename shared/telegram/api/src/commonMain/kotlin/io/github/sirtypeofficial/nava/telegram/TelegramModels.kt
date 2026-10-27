// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

data class TelegramCredentials(
    val apiId: Int,
    val apiHash: String,
)

enum class TelegramChatKind { Private, Group, Channel, Unknown }

data class TelegramChat(
    val id: Long,
    val title: String,
    val kind: TelegramChatKind = TelegramChatKind.Unknown,
)

data class TelegramAudio(
    val chatId: Long,
    val messageId: Long,
    val fileId: Int,
    val fileUniqueId: String,
    val title: String,
    val performer: String,
    val durationSec: Int,
    val size: Long,
    val mimeType: String,
    val fileName: String,
)

data class DownloadProgress(
    val fileId: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val localPath: String,
    val completed: Boolean,
    val downloadOffset: Long = 0L,
    val downloadedPrefixSize: Long = 0L,
    val canBeDownloaded: Boolean = true,
)

fun isTelegramAudioMime(mimeType: String): Boolean {
    val mime = mimeType.trim().lowercase()
    return mime.startsWith("audio/") && mime.length > "audio/".length
}

/** A failed TDLib call. The message is omitted so a phone number cannot leak into logs. */
class TelegramRequestException(
    val type: AuthErrorType,
    val retryAfterSeconds: Int = 0,
    val code: Int = 0,
) : Exception()
