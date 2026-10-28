// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TelegramDownloadLocationsTest {
    @Test
    fun classifiesOfficialMediaStoreRelativePath() {
        val source = TelegramDownloadLocations.classify(
            "Android/media/org.telegram.messenger/Telegram/Telegram Audio/",
        )
        assertEquals("org.telegram.messenger", source?.clientPackage)
        assertEquals(TelegramFolderKind.Audio, source?.folder)
    }

    @Test
    fun classifiesAbsoluteDataPathAndOtherClients() {
        val audio = TelegramDownloadLocations.classify(
            "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Audio/آهنگ.mp3",
        )
        assertEquals(TelegramFolderKind.Audio, audio?.folder)
        assertEquals("org.telegram.messenger", audio?.clientPackage)

        val web = TelegramDownloadLocations.classify(
            "Android/media/org.telegram.messenger.web/Telegram/Telegram Documents/note.mp3",
        )
        assertEquals("org.telegram.messenger.web", web?.clientPackage)
        assertEquals(TelegramFolderKind.Documents, web?.folder)

        val beta = TelegramDownloadLocations.classify(
            "android/media/ORG.TELEGRAM.MESSENGER.BETA/telegram/telegram files/a.ogg",
        )
        assertEquals("org.telegram.messenger.beta", beta?.clientPackage)
        assertEquals(TelegramFolderKind.Files, beta?.folder)

        val plus = TelegramDownloadLocations.classify(
            "Android/media/org.telegram.plus/Telegram/Telegram Music/a.mp3",
        )
        assertEquals("org.telegram.plus", plus?.clientPackage)
        assertEquals(TelegramFolderKind.Music, plus?.folder)

        val x = TelegramDownloadLocations.classify(
            "Android/media/org.thunderdog.challegram/Telegram/Telegram Audio/a.mp3",
        )
        assertEquals("org.thunderdog.challegram", x?.clientPackage)

        val nekogram = TelegramDownloadLocations.classify(
            "Android/media/tw.nekomimi.nekogram/Telegram/Telegram Audio/a.mp3",
        )
        assertEquals("tw.nekomimi.nekogram", nekogram?.clientPackage)

        val nekox = TelegramDownloadLocations.classify(
            "Android/media/nekox.messenger/Telegram/Telegram Documents/a.mp3",
        )
        assertEquals("nekox.messenger", nekox?.clientPackage)

        val nagram = TelegramDownloadLocations.classify(
            "Android/media/xyz.nextalone.nagram/Telegram/Telegram Files/a.mp3",
        )
        assertEquals("xyz.nextalone.nagram", nagram?.clientPackage)

        val extera = TelegramDownloadLocations.classify(
            "Android/media/com.exteragram.messenger/Telegram/Telegram Music/a.mp3",
        )
        assertEquals("com.exteragram.messenger", extera?.clientPackage)
    }

    @Test
    fun classifiesBackslashLegacyAndDownloadRoots() {
        val documents = TelegramDownloadLocations.classify(
            "Android\\media\\org.telegram.messenger\\Telegram\\Telegram Documents\\a.ogg",
        )
        assertEquals(TelegramFolderKind.Documents, documents?.folder)

        val legacy = TelegramDownloadLocations.classify(
            "/storage/emulated/0/Telegram/Telegram Music/a.mp3",
        )
        assertEquals("org.telegram.messenger", legacy?.clientPackage)
        assertEquals(TelegramFolderKind.Music, legacy?.folder)

        val download = TelegramDownloadLocations.classify("/storage/emulated/0/Download/Telegram/a.mp3")
        assertEquals("org.telegram.messenger", download?.clientPackage)
        assertEquals(TelegramFolderKind.Download, download?.folder)

        val nekogram = TelegramDownloadLocations.classify("Download/Nekogram/song.mp3")
        assertEquals("tw.nekomimi.nekogram", nekogram?.clientPackage)
        assertEquals(TelegramFolderKind.Download, nekogram?.folder)

        val telegramX = TelegramDownloadLocations.classify("Downloads/Telegram X/song.mp3")
        assertEquals("org.thunderdog.challegram", telegramX?.clientPackage)
        assertEquals(TelegramFolderKind.Download, telegramX?.folder)
    }

    @Test
    fun classifiesDocumentIdsAndGenericFolders() {
        val document = TelegramDownloadLocations.classify(
            "primary:Android/media/org.telegram.messenger/Telegram/Telegram Files/a.mp3",
        )
        assertEquals(TelegramFolderKind.Files, document?.folder)
        assertEquals("org.telegram.messenger", document?.clientPackage)

        val encoded = TelegramDownloadLocations.classify(
            "content://com.android.externalstorage.documents/document/primary%3AAndroid%2Fmedia%2Forg.telegram.messenger%2FTelegram%2FTelegram%20Audio%2Fa.mp3",
        )
        assertEquals(TelegramFolderKind.Audio, encoded?.folder)

        val generic = TelegramDownloadLocations.classify("/sdcard/keep/Telegram Documents/voice.ogg")
        assertNull(generic?.clientPackage)
        assertEquals(TelegramFolderKind.Documents, generic?.folder)
    }

    @Test
    fun rejectsUnrelatedTelegramNames() {
        assertNull(TelegramDownloadLocations.classify("/storage/emulated/0/MyTelegramBackup/song.mp3"))
        assertNull(TelegramDownloadLocations.classify("Download/TelegramBackup/song.mp3"))
        assertNull(TelegramDownloadLocations.classify("Music/song.mp3"))
        assertNull(TelegramDownloadLocations.classify(""))
    }

    @Test
    fun tagsATelegramPathAsDownloadedAndLeavesOtherMusicAlone() {
        assertEquals(
            TelegramDownloadLocations.DOWNLOADED_SOURCE,
            TelegramDownloadLocations.sourceKindForPaths(
                "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Audio/a.mp3",
                "Android/media/org.telegram.messenger/Telegram/Telegram Audio",
            ),
        )
        assertEquals(
            "mediaStore",
            TelegramDownloadLocations.sourceKindForPaths("/storage/emulated/0/Music/a.mp3", "Music"),
        )
    }
}
