// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.credentials

import java.util.Properties

data class TelegramCredentialPrefill(
    val apiId: Int,
    val apiHash: String,
)

object TelegramCredentialParser {
    fun parse(fileText: String?, envApiId: String?, envApiHash: String?): TelegramCredentialPrefill {
        val props = Properties()
        if (!fileText.isNullOrEmpty()) {
            props.load(fileText.reader())
        }
        val fileId = props.getProperty("telegram.apiId")?.trim().orEmpty()
        val fileHash = props.getProperty("telegram.apiHash")?.trim().orEmpty()
        val idText = envApiId?.trim()?.takeIf { it.isNotEmpty() } ?: fileId
        val hashText = envApiHash?.trim()?.takeIf { it.isNotEmpty() } ?: fileHash
        return TelegramCredentialPrefill(
            apiId = idText.toIntOrNull() ?: 0,
            apiHash = hashText,
        )
    }
}
