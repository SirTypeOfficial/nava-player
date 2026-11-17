// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShizukuSourceTest {
    private val root = "/storage/emulated/0/Android/data/org.telegram.messenger/files/Telegram"
    private val song = "$root/Telegram Audio/song.mp3"

    @Test
    fun availabilityFollowsInstallBinderAndPermission() {
        assertEquals(ShizukuAvailability.NotApplicable, shizukuAvailability(22, true, true, false, true))
        assertEquals(ShizukuAvailability.NotInstalled, shizukuAvailability(34, false, false, false, false))
        assertEquals(ShizukuAvailability.NotRunning, shizukuAvailability(34, true, false, false, false))
        assertEquals(ShizukuAvailability.NotRunning, shizukuAvailability(34, true, true, true, true))
        assertEquals(ShizukuAvailability.PermissionNeeded, shizukuAvailability(34, true, true, false, false))
        assertEquals(ShizukuAvailability.Connected, shizukuAvailability(34, true, true, false, true))
    }

    @Test
    fun binderDeathDropsToNotRunningAndLeavesAMissingInstallAlone() {
        assertEquals(ShizukuAvailability.NotRunning, availabilityAfterBinderDeath(ShizukuAvailability.Connected))
        assertEquals(ShizukuAvailability.NotRunning, availabilityAfterBinderDeath(ShizukuAvailability.PermissionNeeded))
        assertEquals(ShizukuAvailability.NotInstalled, availabilityAfterBinderDeath(ShizukuAvailability.NotInstalled))
    }

    @Test
    fun officialPrivateRootsAreListedAndLookalikesAreRejected() {
        assertTrue(isAllowedTelegramDataPath(song))
        assertTrue(isAllowedTelegramDataPath("/storage/emulated/10/Android/data/org.telegram.messenger.web/files/Telegram"))
        assertTrue(isAllowedTelegramDataPath("/data/media/0/Android/data/org.telegram.messenger.beta/files/Telegram/a"))
        assertTrue(isAllowedTelegramDataPath("/storage/emulated/0/Android/data/org.telegram.plus/files/Telegram/a.mp3"))
        assertTrue(
            isAllowedTelegramDataPath(
                "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Audio/a.mp3",
            ),
        )
        assertTrue(
            isAllowedTelegramDataPath(
                "/storage/ABCD-1234/Android/data/org.thunderdog.challegram/files/Telegram/a.ogg",
            ),
        )
        assertTrue(isAllowedTelegramDataPath("/storage/emulated/0/Android/data/org.telegram.messenger/cache/a.ogg"))
        assertTrue(isAllowedTelegramDataPath("/mnt/media_rw/ABCD-1234/Music/Telegram/a.mp3"))
        assertFalse(isAllowedTelegramDataPath("/storage/emulated/0/Music/Amir Tataloo/a.mp3"))
        assertFalse(isAllowedTelegramDataPath("/storage/emulated/0/Music/CD 1/a.mp3"))
        assertFalse(isAllowedTelegramDataPath("/storage/emulated/0/Android/data/org.telegram.messenger.evil/files/Telegram/a.mp3"))
        assertFalse(isAllowedTelegramDataPath("/storage/emulated/0/Android/data/org.telegram.messenger/files/TelegramExtra/a.mp3"))
        assertFalse(isAllowedTelegramDataPath("/tmp/Android/data/org.telegram.messenger/files/Telegram/a.mp3"))
        assertFalse(isAllowedTelegramDataPath("$root/../secret.mp3"))
    }

    @Test
    fun traversalAndSymlinksAreRejectedAfterCanonicalResolution() {
        val escaped = "$root/Telegram Audio/../../org.telegram.plus/secret.mp3"
        val link = "$root/Telegram Audio/link.mp3"
        val outside = "/data/data/com.evil/secret.mp3"
        val canonical = mapOf(link to outside)
        fun resolve(path: String): String = canonical[path] ?: lexicalCanonical(path)
        val kept = filterTelegramCandidates(
            files = listOf(
                AudioCandidateRecord(song, 10, 5),
                AudioCandidateRecord(escaped, 10, 5),
                AudioCandidateRecord(link, 10, 5),
            ),
            sinceMillis = 0,
            offset = 0,
            limit = 10,
            canonical = ::resolve,
        )
        assertEquals(listOf(song), kept.map { it.path })
    }

    @Test
    fun pagingSkipsOlderFilesAndReturnsOnePage() {
        val files = listOf(
            AudioCandidateRecord("$song.1", 1, 10),
            AudioCandidateRecord("$song.2", 1, 20),
            AudioCandidateRecord("$song.3", 1, 30),
        )
        val page = pageAudioCandidates(files, sinceMillis = 20, offset = 1, limit = 1)
        assertEquals(listOf("$song.3"), page.map { it.path })
        assertEquals(emptyList(), pageAudioCandidates(files, 0, offset = 5, limit = 2))
    }

    @Test
    fun playbackUriRoundTripsAndBlocksWhenShizukuIsDown() {
        val uri = shizukuPlaybackUri("$root/Telegram Audio/آهنگ.mp3")
        assertEquals("$root/Telegram Audio/آهنگ.mp3", pathFromShizukuPlaybackUri(uri))
        assertTrue(isShizukuPlaybackUri(uri))
        assertTrue(shizukuPlaybackBlocked(uri, ready = false))
        assertFalse(shizukuPlaybackBlocked(uri, ready = true))
        assertNull(pathFromShizukuPlaybackUri("content://media/external/audio/media/1"))
        assertEquals("Telegram Audio/song.mp3", relativeTelegramPath(song))
    }

    @Test
    fun unchangedSizeAndMtimeAreNotReadAgain() {
        val same = file("same", modified = 5)
        val changed = file("changed", modified = 9)
        val plan = partitionExternalFiles(
            listOf(same, changed),
            mapOf(same.documentUri to ExternalFingerprint(same.documentUri, same.sizeBytes, same.lastModifiedMs)),
        )
        assertEquals(listOf(changed.documentUri), plan.read.map { it.documentUri })
        assertEquals(listOf(same.documentUri), plan.unchanged.map { it.documentUri })
    }
}

private fun lexicalCanonical(path: String): String {
    val parts = ArrayDeque<String>()
    path.replace('\\', '/').split('/').forEach { segment ->
        when (segment) {
            "", "." -> Unit
            ".." -> if (parts.isNotEmpty()) parts.removeLast()
            else -> parts.addLast(segment)
        }
    }
    return "/" + parts.joinToString("/")
}

private fun file(name: String, modified: Long) = FileEntry(
    sourceId = "shizuku",
    documentId = name,
    documentUri = "content://shizuku/$name",
    displayName = name,
    relativePath = name,
    sizeBytes = 10,
    lastModifiedMs = modified,
    mimeType = null,
)
