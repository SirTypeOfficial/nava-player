// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram.platform

import io.github.sirtypeofficial.nava.telegram.CodeDelivery
import io.github.sirtypeofficial.nava.telegram.CodeInfo
import io.github.sirtypeofficial.nava.telegram.DownloadProgress
import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import io.github.sirtypeofficial.nava.telegram.TelegramChatKind
import io.github.sirtypeofficial.nava.telegram.isTelegramAudioFile
import org.drinkless.tdlib.TdApi

internal fun TdApi.AuthenticationCodeInfo.toCodeInfo(): CodeInfo = CodeInfo(
    type = type.toDelivery(),
    length = type.codeLength(),
    nextType = nextType?.toDelivery(),
    timeoutSeconds = timeout,
)

private fun TdApi.AuthenticationCodeType.toDelivery(): CodeDelivery = when (this) {
    is TdApi.AuthenticationCodeTypeTelegramMessage -> CodeDelivery.TelegramMessage
    is TdApi.AuthenticationCodeTypeSms -> CodeDelivery.Sms
    is TdApi.AuthenticationCodeTypeSmsWord -> CodeDelivery.SmsWord
    is TdApi.AuthenticationCodeTypeSmsPhrase -> CodeDelivery.SmsPhrase
    is TdApi.AuthenticationCodeTypeCall -> CodeDelivery.Call
    is TdApi.AuthenticationCodeTypeFlashCall -> CodeDelivery.FlashCall
    is TdApi.AuthenticationCodeTypeMissedCall -> CodeDelivery.MissedCall
    is TdApi.AuthenticationCodeTypeFragment -> CodeDelivery.Fragment
    is TdApi.AuthenticationCodeTypeFirebaseAndroid,
    is TdApi.AuthenticationCodeTypeFirebaseIos,
    -> CodeDelivery.Firebase
    else -> CodeDelivery.Other
}

private fun TdApi.AuthenticationCodeType.codeLength(): Int = when (this) {
    is TdApi.AuthenticationCodeTypeTelegramMessage -> length
    is TdApi.AuthenticationCodeTypeSms -> length
    is TdApi.AuthenticationCodeTypeCall -> length
    is TdApi.AuthenticationCodeTypeMissedCall -> length
    is TdApi.AuthenticationCodeTypeFragment -> length
    is TdApi.AuthenticationCodeTypeFirebaseAndroid -> length
    is TdApi.AuthenticationCodeTypeFirebaseIos -> length
    else -> 0
}

internal fun TdApi.File.toProgress(): DownloadProgress {
    val total = if (size > 0) size else expectedSize
    val localFile = local
    return DownloadProgress(
        fileId = id,
        downloadedBytes = localFile?.downloadedSize ?: 0L,
        totalBytes = total,
        localPath = localFile?.path.orEmpty(),
        completed = localFile?.isDownloadingCompleted == true,
        downloadOffset = localFile?.downloadOffset ?: 0L,
        downloadedPrefixSize = localFile?.downloadedPrefixSize ?: 0L,
        canBeDownloaded = localFile?.canBeDownloaded ?: true,
    )
}

internal fun TdApi.ChatType?.toKind(): TelegramChatKind = when (this) {
    is TdApi.ChatTypePrivate, is TdApi.ChatTypeSecret -> TelegramChatKind.Private
    is TdApi.ChatTypeBasicGroup -> TelegramChatKind.Group
    is TdApi.ChatTypeSupergroup -> if (isChannel) TelegramChatKind.Channel else TelegramChatKind.Group
    else -> TelegramChatKind.Unknown
}

internal fun TdApi.Message.toAudioOrNull(): TelegramAudio? = when (val body = content) {
    is TdApi.MessageAudio -> body.toTelegramAudio(chatId, id)
    is TdApi.MessageDocument -> body.toTelegramAudio(chatId, id)
    else -> null
}

private fun TdApi.MessageAudio.toTelegramAudio(chatId: Long, messageId: Long): TelegramAudio? {
    val description = audio ?: return null
    val file = description.audio ?: return null
    return TelegramAudio(
        chatId = chatId,
        messageId = messageId,
        fileId = file.id,
        fileUniqueId = file.remote?.uniqueId.orEmpty(),
        title = description.title.orEmpty(),
        performer = description.performer.orEmpty(),
        durationSec = description.duration,
        size = file.size,
        mimeType = description.mimeType.orEmpty(),
        fileName = description.fileName.orEmpty(),
    )
}

private fun TdApi.MessageDocument.toTelegramAudio(chatId: Long, messageId: Long): TelegramAudio? {
    val description = document ?: return null
    if (!isTelegramAudioFile(description.mimeType.orEmpty(), description.fileName.orEmpty())) return null
    val file = description.document ?: return null
    val name = description.fileName.orEmpty()
    return TelegramAudio(
        chatId = chatId,
        messageId = messageId,
        fileId = file.id,
        fileUniqueId = file.remote?.uniqueId.orEmpty(),
        title = name.substringBeforeLast('.').ifBlank { name },
        performer = "",
        durationSec = 0,
        size = file.size,
        mimeType = description.mimeType.orEmpty(),
        fileName = name,
    )
}
