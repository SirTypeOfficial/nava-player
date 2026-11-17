// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.StoredCopyRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
        assertEquals(1, groups.size)
        assertEquals("Night", groups.single().sourceLabel)
        assertEquals(1, groups.single().count)
        assertFalse(groups.single().id.startsWith("folder-chat:"))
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
        assertEquals(1, groups.single().count)
        assertTrue(groups.single().id.startsWith("artist:"))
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
        assertEquals("Telegram", groups.single().sourceLabel)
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
        assertEquals("Night Channel", groups.single().sourceLabel)
        assertFalse(groups.single().title.contains("Night"))
    }

    @Test
    fun musicFoldersAreNotTelegramGroups() {
        val tataloo = row(
            id = "ms:t",
            source = "mediaStore",
            folder = "Music/Amir Tataloo",
            path = "/storage/emulated/0/Music/Amir Tataloo/a.mp3",
            artist = "Amir Tataloo",
            album = "CD 1",
        )
        val cd = row(
            id = "ms:cd",
            source = "mediaStore",
            folder = "Music/CD 1",
            path = "/storage/emulated/0/Music/CD 1/b.mp3",
            artist = "Someone",
            album = "CD 1",
        )
        val files = row(
            id = "ms:files",
            source = "mediaStore",
            folder = "Music/files",
            path = "/storage/emulated/0/Music/files/c.mp3",
        )
        val telegram = row(
            id = "ms:tg",
            source = "telegram_downloaded",
            folder = "Android/media/org.telegram.messenger/Telegram/Telegram Audio",
            path = "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Audio/d.mp3",
            artist = "Ada",
            album = "Night",
        )
        val groups = telegramGroups(listOf(tataloo, cd, files, telegram), listOf(tataloo, cd, files, telegram), emptyMap())
        assertEquals("Ada", groups.single().title)
        assertEquals("Night", groups.single().album)
        assertTrue(groups.none { it.title.contains("Amir") || it.title == "CD 1" || it.title == "files" })
        assertFalse(isTelegramSource("mediaStore", tataloo.displayPath, tataloo.relativeFolder))
        assertFalse(isTelegramSource("mediaStore", cd.displayPath, cd.relativeFolder))
        assertTrue(isTelegramSource(telegram.sourceKind, telegram.displayPath, telegram.relativeFolder))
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
    artist: String = "",
    album: String? = null,
) = StoredCopyRow(
    id = id,
    sourceKind = source,
    accountScope = "device",
    title = id,
    artistDisplay = artist,
    albumDisplay = album,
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
