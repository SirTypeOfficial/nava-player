// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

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

        val desktop = TelegramDownloadLocations.classify("/storage/ABCD-1234/Download/Telegram Desktop/a.mp3")
        assertEquals("org.telegram.messenger", desktop?.clientPackage)
        assertEquals(TelegramFolderKind.Download, desktop?.folder)

        assertNull(TelegramDownloadLocations.classify("/sdcard/keep/Telegram Documents/voice.ogg"))
    }

    @Test
    fun classifiesOfficialTreesOnPrimaryAndSdCard() {
        val trees = listOf(
            "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Audio/a.mp3" to TelegramFolderKind.Audio,
            "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Documents/a.mp3" to TelegramFolderKind.Documents,
            "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Music/a.mp3" to TelegramFolderKind.Music,
            "/storage/ABCD-1234/Android/media/org.telegram.messenger.web/Telegram/Telegram Audio/a.ogg" to TelegramFolderKind.Audio,
            "/mnt/media_rw/ABCD-1234/Android/media/org.thunderdog.challegram/Telegram/Telegram Documents/a.m4a" to TelegramFolderKind.Documents,
            "/storage/emulated/0/Android/data/org.telegram.messenger/files/Telegram/Telegram Audio/a.mp3" to TelegramFolderKind.Audio,
            "/storage/emulated/0/Android/data/org.telegram.messenger/files/Telegram/Voice/note.ogg" to TelegramFolderKind.Download,
            "/storage/emulated/0/Android/data/org.telegram.messenger/cache/note.ogg" to TelegramFolderKind.Files,
            "/storage/emulated/0/Android/data/org.telegram.messenger.web/cache/a.opus" to TelegramFolderKind.Files,
            "/storage/ABCD-1234/Android/data/org.thunderdog.challegram/files/Telegram/Telegram Music/a.flac" to TelegramFolderKind.Music,
            "/storage/emulated/0/Music/Telegram/a.mp3" to TelegramFolderKind.Music,
            "/storage/emulated/0/Download/Telegram/a.mp3" to TelegramFolderKind.Download,
            "/storage/ABCD-1234/Downloads/Telegram Desktop/a.wav" to TelegramFolderKind.Download,
        )
        for ((path, kind) in trees) {
            val source = TelegramDownloadLocations.classify(path)
            assertEquals(kind, source?.folder, path)
            assertTrue(source?.clientPackage != null, path)
        }
        assertTrue(
            TelegramDownloadLocations.isAlwaysIndexedTelegramPath(
                "Android/media/org.telegram.messenger/Telegram/Telegram Audio/a.mp3",
            ),
        )
        assertFalse(
            TelegramDownloadLocations.isAlwaysIndexedTelegramPath(
                "/storage/emulated/0/Android/data/org.telegram.messenger/files/Telegram/Telegram Audio/a.mp3",
            ),
        )
    }

    @Test
    fun ordinaryMusicFoldersAreNotTelegram() {
        val rejected = listOf(
            "/storage/emulated/0/Music/Amir Tataloo/a.mp3",
            "/storage/emulated/0/Music/CD 1/a.mp3",
            "/storage/emulated/0/Music/files/a.mp3",
            "/storage/emulated/0/Music/Amir Tataloo/Telegram/a.mp3",
            "/storage/emulated/0/Download/a.mp3",
            "/storage/emulated/0/DCIM/a.mp3",
            "/storage/emulated/0/WhatsApp/Media/WhatsApp Audio/a.mp3",
            "/storage/emulated/0/Android/data/org.telegram.messenger/files/TelegramExtra/a.mp3",
            "/storage/emulated/0/Android/media/com.example.player/Telegram/Telegram Audio/a.mp3",
        )
        for (path in rejected) {
            assertNull(TelegramDownloadLocations.classify(path), path)
        }
    }

    @Test
    fun classifiesForksByFolderLayout() {
        val documents = TelegramDownloadLocations.classify(
            "/storage/emulated/0/Android/data/org.example.fork/files/Telegram/Telegram Documents/a.mp3",
        )
        assertEquals("org.example.fork", documents?.clientPackage)
        assertEquals(TelegramFolderKind.Documents, documents?.folder)

        val music = TelegramDownloadLocations.classify(
            "/storage/emulated/0/Android/media/org.example.fork/Telegram/Telegram Music/a.mp3",
        )
        assertEquals("org.example.fork", music?.clientPackage)
        assertEquals(TelegramFolderKind.Music, music?.folder)

        assertNull(TelegramDownloadLocations.classify("/storage/emulated/0/Android/data/org.example.fork/cache/a.mp3"))
        assertNull(TelegramDownloadLocations.classify("/storage/emulated/0/Android/data/org.example.fork/files/Telegram/a.mp3"))
    }

    @Test
    fun classifiesForksByFolderLayout() {
        val documents = TelegramDownloadLocations.classify(
            "/storage/emulated/0/Android/data/org.example.fork/files/Telegram/Telegram Documents/a.mp3",
        )
        assertEquals("org.example.fork", documents?.clientPackage)
        assertEquals(TelegramFolderKind.Documents, documents?.folder)

        val music = TelegramDownloadLocations.classify(
            "/storage/emulated/0/Android/media/org.example.fork/Telegram/Telegram Music/a.mp3",
        )
        assertEquals("org.example.fork", music?.clientPackage)
        assertEquals(TelegramFolderKind.Music, music?.folder)

        assertNull(TelegramDownloadLocations.classify("/storage/emulated/0/Android/data/org.example.fork/cache/a.mp3"))
        assertNull(TelegramDownloadLocations.classify("/storage/emulated/0/Android/data/org.example.fork/files/Telegram/a.mp3"))
    }

    @Test
    fun classifiesForksByFolderLayout() {
        val documents = TelegramDownloadLocations.classify(
            "/storage/emulated/0/Android/data/org.example.fork/files/Telegram/Telegram Documents/a.mp3",
        )
        assertEquals("org.example.fork", documents?.clientPackage)
        assertEquals(TelegramFolderKind.Documents, documents?.folder)

        val music = TelegramDownloadLocations.classify(
            "/storage/emulated/0/Android/media/org.example.fork/Telegram/Telegram Music/a.mp3",
        )
        assertEquals("org.example.fork", music?.clientPackage)
        assertEquals(TelegramFolderKind.Music, music?.folder)

        assertNull(TelegramDownloadLocations.classify("/storage/emulated/0/Android/data/org.example.fork/cache/a.mp3"))
        assertNull(TelegramDownloadLocations.classify("/storage/emulated/0/Android/data/org.example.fork/files/Telegram/a.mp3"))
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
