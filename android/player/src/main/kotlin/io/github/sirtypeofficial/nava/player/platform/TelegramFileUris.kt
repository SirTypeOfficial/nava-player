// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyId

const val TELEGRAM_URI_SCHEME = "nava-tg"

fun telegramFileUri(fileId: Int): String = "$TELEGRAM_URI_SCHEME://file/$fileId"

fun telegramFileId(uri: String): Int? {
    val marker = "$TELEGRAM_URI_SCHEME://file/"
    if (!uri.startsWith(marker)) return null
    return uri.removePrefix(marker).substringBefore('/').substringBefore('?').toIntOrNull()
}

fun playbackUri(copyId: CopyId, telegramFileId: Int?): String? =
    localContentUri(copyId) ?: telegramFileId?.let(::telegramFileUri)
