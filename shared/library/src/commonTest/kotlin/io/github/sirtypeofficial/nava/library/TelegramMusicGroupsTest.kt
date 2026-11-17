// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.StoredCopyRow
import kotlin.test.Test
import kotlin.test.assertEquals

class TelegramMusicGroupsTest {
    @Test
    fun chatTitleGroupsALinkedFileAndSkipsTheCloudCopy() {
        val local = row(
            id = "ms:1",
            source = "telegram_downloaded",
            folder = "Android/media/org.telegram.messenger/Telegram/Telegram Audio",
            path = "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Audio/a.mp3",
        )
        val cloud = row(id = "tg:1", source = "telegram", chatId = 9, localCopyId = "ms:1", remote = "unique")
        val groups = telegramGroups(listOf(local, cloud), listOf(local, cloud), mapOf(9L to "Night"))
        assertEquals("chat:9", groups.single().id)
        assertEquals("Night", groups.single().title)
        assertEquals(1, groups.single().count)
    }

    @Test
    fun chatIdGroupsASongWhenTheTitleWasNeverSaved() {
        val local = row(
            id = "ms:1",
            source = "telegram_downloaded",
            folder = "Android/media/org.telegram.messenger/Telegram/Telegram Audio",
            path = "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Audio/a.mp3",
        )
        val cloud = row(id = "tg:1", source = "telegram", chatId = 9, localCopyId = "ms:1", remote = "unique")
        val groups = telegramGroups(listOf(local, cloud), listOf(local, cloud), emptyMap())
        assertEquals("chat:9", groups.single().id)
        assertEquals(1, groups.single().count)
    }

    @Test
    fun missingChatMetadataUsesTheDownloadSubfolder() {
        val file = row(
            id = "ms:2",
            source = "telegram_downloaded",
            folder = "Download/Telegram",
            path = "/storage/emulated/0/Download/Telegram/b.mp3",
        )
        val groups = telegramGroups(listOf(file), listOf(file), emptyMap())
        assertEquals("folder:download", groups.single().id)
        assertEquals(1, groups.single().count)
    }

    @Test
    fun folderNameIsTheChatWhenNoMessageIsLinked() {
        val file = row(
            id = "saf:1",
            source = "telegram_downloaded",
            folder = "Download/Telegram/Night Channel",
            path = "Download/Telegram/Night Channel/a.mp3",
        )
        val groups = telegramGroups(listOf(file), listOf(file), emptyMap())
        assertEquals("Night Channel", groups.single().title)
    }
}

private fun row(
    id: String,
    source: String,
    folder: String? = null,
    path: String? = null,
    chatId: Long? = null,
    localCopyId: String? = null,
    remote: String? = null,
) = StoredCopyRow(
    id = id,
    sourceKind = source,
    accountScope = "device",
    title = id,
    artistDisplay = "",
    albumDisplay = null,
    durationMs = 1,
    bitrateBps = null,
    codec = "Mp3",
    lossless = false,
    sizeBytes = 1,
    clusterId = null,
    addedAtMs = 1,
    displayPath = path,
    downloaded = 1,
    relativeFolder = folder,
    chatId = chatId,
    albumId = null,
    manualPreferred = false,
    memberCount = 1,
    mediaStoreAlbumId = null,
    preferredCopyId = null,
    localCopyId = localCopyId,
    mediaStoreId = null,
    remoteUniqueId = remote,
)
