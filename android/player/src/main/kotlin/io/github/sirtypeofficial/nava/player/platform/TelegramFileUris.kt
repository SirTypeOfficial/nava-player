// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyId
import java.io.File

const val TELEGRAM_URI_SCHEME = "nava-tg"

fun telegramFileUri(fileId: Int): String = "$TELEGRAM_URI_SCHEME://file/$fileId"

fun telegramFileId(uri: String): Int? {
    val marker = "$TELEGRAM_URI_SCHEME://file/"
    if (!uri.startsWith(marker)) return null
    return uri.removePrefix(marker).substringBefore('/').substringBefore('?').toIntOrNull()
}

fun playbackUri(copyId: CopyId, telegramFileId: Int?, linkedLocalUri: String? = null): String? {
    usableLocalUri(linkedLocalUri)?.let { return it }
    return localContentUri(copyId) ?: telegramFileId?.let(::telegramFileUri)
}

/** A content URI is used as stored. A filesystem path is used only when the file can be read. */
fun usableLocalUri(uri: String?): String? {
    if (uri.isNullOrBlank()) return null
    if (uri.startsWith("content:")) return uri
    if (uri.startsWith("file:")) {
        val path = uri.removePrefix("file://")
        val file = File(path)
        return if (file.isFile && file.canRead()) uri else null
    }
    val file = File(uri)
    return if (file.isFile && file.canRead()) file.toURI().toString() else null
}
