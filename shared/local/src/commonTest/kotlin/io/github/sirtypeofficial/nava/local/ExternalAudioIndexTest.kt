// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExternalAudioIndexTest {
    @Test
    fun walkSkipsUnchangedFilesAndALostGrantShowsTheCard() {
        val tree = mapOf(
            "root" to listOf(
                DocumentChild("dir", "Album", DOCUMENT_DIRECTORY),
                file("b", "keep.mp3", size = 10, modified = 5),
            ),
            "dir" to listOf(file("c", "new.flac", size = 20, modified = 9)),
        )
        val walked = walkDocumentTree("root") { parent -> tree[parent].orEmpty() }.toList()
        assertEquals(listOf("b", "c"), walked.map { it.documentId })
        val entries = walked.map { child ->
            FileEntry(
                sourceId = "saf:tree",
                documentId = child.documentId,
                documentUri = "content://docs/${child.documentId}",
                displayName = child.displayName,
                relativePath = "Music/Telegram/${child.displayName}",
                sizeBytes = child.sizeBytes,
                lastModifiedMs = child.lastModifiedMs,
                mimeType = "application/octet-stream",
            )
        }
        val known = mapOf(
            "content://docs/b" to ExternalFingerprint("content://docs/b", 10, 5),
        )
        val plan = partitionExternalFiles(entries, known)
        assertEquals(listOf("c"), plan.read.map { it.documentId })
        assertEquals(listOf("b"), plan.unchanged.map { it.documentId })
        assertTrue(shouldKeepExternalAudio("application/octet-stream", "fLaC".encodeToByteArray(), 40_000, 30_000))
        assertFalse(shouldKeepExternalAudio("application/octet-stream", "fLaC".encodeToByteArray(), 1_000, 30_000))
        assertFalse(shouldKeepExternalAudio("text/plain", "hello".encodeToByteArray(), 40_000, 30_000))
        val granted = listOf("content://com.android.externalstorage.documents/tree/primary%3AMusic%2FTelegram")
        assertFalse(showsTelegramGrant(granted, TelegramGrantKind.SavedMusic))
        assertTrue(showsTelegramGrant(emptyList(), TelegramGrantKind.SavedMusic))
        assertTrue(showsTelegramGrant(granted, TelegramGrantKind.OtherApps))
        val media = "content://com.android.externalstorage.documents/tree/primary%3AAndroid%2Fmedia%2Forg.telegram.messenger%2FTelegram"
        assertFalse(showsTelegramGrant(listOf(media), TelegramGrantKind.OtherApps))
        assertEquals(null, telegramGrantKind("primary:Android/data/org.telegram.messenger/files"))
    }

    @Test
    fun publicTelegramFoldersStayIndexedAndPrivateDataDoesNot() {
        assertEquals(TelegramFolderKind.Music, TelegramDownloadLocations.classify("Music/Telegram/a.mp3")?.folder)
        assertEquals(TelegramFolderKind.Download, TelegramDownloadLocations.classify("/sdcard/Telegram/voice")?.folder)
        assertTrue(TelegramDownloadLocations.isAlwaysIndexedTelegramPath("Music/Telegram"))
        assertTrue(TelegramDownloadLocations.isAlwaysIndexedTelegramPath("Download/Telegram/a.mp3"))
        assertTrue(
            TelegramDownloadLocations.isAlwaysIndexedTelegramPath(
                "Android/media/org.telegram.plus/Telegram/song.mp3",
            ),
        )
        assertEquals(
            TelegramFolderKind.Audio,
            TelegramDownloadLocations.classify(
                "Android/data/org.telegram.messenger/files/Telegram/Telegram Audio/a.mp3",
            )?.folder,
        )
        assertFalse(
            TelegramDownloadLocations.isAlwaysIndexedTelegramPath(
                "Android/data/org.telegram.messenger/files/Telegram/Telegram Audio/a.mp3",
            ),
        )
    }
}

private fun file(id: String, name: String, size: Long, modified: Long) = DocumentChild(
    documentId = id,
    displayName = name,
    mimeType = "application/octet-stream",
    sizeBytes = size,
    lastModifiedMs = modified,
)
