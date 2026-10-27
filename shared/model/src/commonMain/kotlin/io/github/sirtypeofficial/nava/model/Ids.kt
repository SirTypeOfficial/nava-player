// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

@JvmInline
value class CopyId(val value: String)

@JvmInline
value class ClusterId(val value: String)

@JvmInline
value class AccountId(val value: String)

@JvmInline
value class AlbumId(val value: String)

@JvmInline
value class ArtistId(val value: String)

@JvmInline
value class PlaylistId(val value: String)

object AccountIds {
    val device: AccountId = AccountId("device")
    val demo: AccountId = AccountId("demo")
}

object CopyIds {
    fun telegram(accountId: AccountId, chatId: Long, messageId: Long): CopyId =
        CopyId("tg:${accountId.value}:$chatId:$messageId")

    fun mediaStore(volumeName: String, mediaStoreId: Long): CopyId =
        CopyId("ms:$volumeName:$mediaStoreId")

    fun saf(documentUri: String): CopyId =
        CopyId("saf:${Sha256.hex(documentUri.encodeToByteArray())}")
}
