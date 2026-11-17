// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TelegramAudioListingTest {
    private val root = "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram"

    @Test
    fun extensionsAndExtensionlessAudio() {
        assertEquals(TelegramListDecision.Take, telegramListDecision("a.MP3"))
        assertEquals(TelegramListDecision.Take, telegramListDecision("a.m4a"))
        assertEquals(TelegramListDecision.Take, telegramListDecision("a.aac"))
        assertEquals(TelegramListDecision.Take, telegramListDecision("a.ogg"))
        assertEquals(TelegramListDecision.Take, telegramListDecision("a.opus"))
        assertEquals(TelegramListDecision.Take, telegramListDecision("a.flac"))
        assertEquals(TelegramListDecision.Take, telegramListDecision("a.wav"))
        assertEquals(TelegramListDecision.Take, telegramListDecision("a.wma"))
        assertEquals(TelegramListDecision.Sniff, telegramListDecision("voice"))
        assertEquals(TelegramListDecision.Sniff, telegramListDecision("clip.mp4"))
        assertEquals(TelegramListDecision.Skip, telegramListDecision("cover.jpg"))
        assertEquals(TelegramListDecision.Skip, telegramListDecision("notes.pdf"))
    }

    @Test
    fun nestedFoldersAreListedAndJunkIsSkipped() {
        val ogg = "OggS".encodeToByteArray() + ByteArray(16)
        val m4a = ByteArray(16).also { bytes ->
            "ftyp".encodeToByteArray().copyInto(bytes, 4)
            "M4A ".encodeToByteArray().copyInto(bytes, 8)
        }
        val tree = mapOf(
            root to listOf(
                entry("Telegram Audio", directory = true),
                entry("empty", directory = true),
                entry("cover.jpg"),
                entry("voice", head = ogg),
            ),
            "$root/Telegram Audio" to listOf(
                entry("Nested", directory = true),
                entry("a.mp3"),
            ),
            "$root/Telegram Audio/Nested" to listOf(
                entry("b.ogg"),
                entry("c.opus"),
                entry("d.m4a"),
                entry("e.flac"),
                entry("clip.mp4", head = m4a),
                entry("movie.mp4", head = "not-audio".encodeToByteArray()),
            ),
            "$root/empty" to emptyList(),
        )
        val listed = listTelegramTree(listOf(root), { parent -> tree[parent] }, allowed = ::allowed)
        assertEquals(
            setOf("voice", "a.mp3", "b.ogg", "c.opus", "d.m4a", "e.flac", "clip.mp4"),
            listed.map { it.path.substringAfterLast('/') }.toSet(),
        )
    }

    @Test
    fun emptyOrUnreadableTreeIsZeroSongsAndGrantRefreshesTheCount() {
        val empty = listTelegramTree(listOf(root), { emptyList() }, allowed = ::allowed)
        assertEquals(0, empty.size)
        val denied = listTelegramTree(listOf(root), { null }, allowed = ::allowed)
        assertEquals(0, denied.size)
        assertEquals(ShizukuAvailability.PermissionNeeded, shizukuAvailability(34, true, true, false, false))
        assertFalse(shizukuAvailability(34, true, true, false, false) == ShizukuAvailability.Connected)
        val after = shizukuAvailability(34, true, true, false, true)
        assertEquals(ShizukuAvailability.Connected, after)
        val found = listTelegramTree(
            listOf(root),
            { listOf(entry("song.mp3", size = 9)) },
            allowed = ::allowed,
        )
        assertEquals(1, found.size)
        assertEquals(0, listTelegramTree(emptyList(), { error("not called") }).size)
    }

    @Test
    fun discoveredVolumesIncludeMediaCacheAndDesktopFolders() {
        val roots = mergeTelegramRoots(emptyList(), listOf("emulated", "ABCD-1234"))
        assertTrue(roots.any { it == "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram" })
        assertTrue(roots.any { it == "/storage/emulated/0/Android/data/org.telegram.messenger/cache" })
        assertTrue(roots.any { it == "/storage/emulated/0/Android/data/org.telegram.messenger.web/files/Telegram" })
        assertTrue(roots.any { it == "/storage/ABCD-1234/Android/media/org.thunderdog.challegram/Telegram" })
        assertTrue(roots.any { it == "/mnt/media_rw/ABCD-1234/Download/Telegram Desktop" })
        assertTrue(roots.any { it == "/storage/emulated/0/Music/Telegram" })
    }

    private fun allowed(path: String): Boolean = isAllowedTelegramDataPath(path)

    private fun entry(
        name: String,
        directory: Boolean = false,
        size: Long = 4,
        head: ByteArray = ByteArray(0),
    ) = TelegramDirEntry(name, directory, size, 10, head)
}
