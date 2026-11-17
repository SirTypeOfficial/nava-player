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
    val localPath: String? = null,
)

/**
 * One page of [TelegramClient.audioPage].
 * [totalCount] is -1 when the server did not say. [nextFromMessageId] is 0 when this is the last page.
 * [failed] means the page must not move the sync cursor.
 */
data class TelegramAudioPage(
    val messages: List<TelegramAudio>,
    val totalCount: Int = -1,
    val nextFromMessageId: Long = 0,
    val failed: Boolean = false,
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

private val TELEGRAM_AUDIO_EXTENSIONS = setOf(
    "mp3", "flac", "m4a", "aac", "ogg", "oga", "opus", "wav", "wma", "alac", "aiff", "aif", "m4b",
)

private val GENERIC_DOCUMENT_MIMES = setOf("application/octet-stream")

/**
 * Audio MIME, or a document with no real type whose name ends with an audio extension.
 * A stated non-audio type (image, pdf, …) is not a song, even when the name looks like one.
 */
fun isTelegramAudioFile(mimeType: String, fileName: String): Boolean {
    if (isTelegramAudioMime(mimeType)) return true
    val mime = mimeType.trim().lowercase()
    if (mime.isNotEmpty() && mime !in GENERIC_DOCUMENT_MIMES) return false
    val name = fileName.trim()
    val dot = name.lastIndexOf('.')
    if (dot <= 0 || dot == name.lastIndex) return false
    return name.substring(dot + 1).lowercase() in TELEGRAM_AUDIO_EXTENSIONS
}

/** A failed TDLib call. The message is omitted so a phone number cannot leak into logs. */
class TelegramRequestException(
    val type: AuthErrorType,
    val retryAfterSeconds: Int = 0,
    val code: Int = 0,
) : Exception()
