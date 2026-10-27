// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram.platform

import io.github.sirtypeofficial.nava.telegram.CodeDelivery
import io.github.sirtypeofficial.nava.telegram.CodeInfo
import io.github.sirtypeofficial.nava.telegram.DownloadProgress
import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import io.github.sirtypeofficial.nava.telegram.TelegramChatKind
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
    return DownloadProgress(
        fileId = id,
        downloadedBytes = local?.downloadedSize ?: 0L,
        totalBytes = total,
        localPath = local?.path.orEmpty(),
        completed = local?.isDownloadingCompleted == true,
    )
}

internal fun TdApi.ChatType?.toKind(): TelegramChatKind = when (this) {
    is TdApi.ChatTypePrivate, is TdApi.ChatTypeSecret -> TelegramChatKind.Private
    is TdApi.ChatTypeBasicGroup -> TelegramChatKind.Group
    is TdApi.ChatTypeSupergroup -> if (isChannel) TelegramChatKind.Channel else TelegramChatKind.Group
    else -> TelegramChatKind.Unknown
}

internal fun TdApi.Message.toAudioOrNull(): TelegramAudio? {
    val audio = (content as? TdApi.MessageAudio)?.audio ?: return null
    val file = audio.audio ?: return null
    return TelegramAudio(
        chatId = chatId,
        messageId = id,
        fileId = file.id,
        fileUniqueId = file.remote?.uniqueId.orEmpty(),
        title = audio.title.orEmpty(),
        performer = audio.performer.orEmpty(),
        durationSec = audio.duration,
        size = file.size,
        mimeType = audio.mimeType.orEmpty(),
        fileName = audio.fileName.orEmpty(),
    )
}
