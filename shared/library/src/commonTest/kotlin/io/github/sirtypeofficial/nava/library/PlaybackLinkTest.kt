// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaybackLinkTest {
    @Test
    fun parsesEncodedPersianFolderAndIgnoresUnknownKeys() {
        val key = "Music/موسیقی"
        val uri = folderShortcutUri(key)
        assertTrue(uri.startsWith("nava://folder/"))
        assertTrue(uri.contains("%2F"))
        assertTrue(uri.endsWith("?play=1"))
        val parsed = parsePlaybackLink(uri) as PlaybackLink.Folder
        assertEquals(key, parsed.key)
        assertTrue(parsed.play)

        val hardcoded = "nava://folder/Music%2F%D9%85%D9%88%D8%B3%DB%8C%D9%82%DB%8C?play=1"
        assertEquals(key, (parsePlaybackLink(hardcoded) as PlaybackLink.Folder).key)

        val targets = PlaybackTargets(
            localFolders = setOf(key),
            telegramGroups = setOf("chat:4"),
            playlistIds = setOf("p1"),
            pinnedKinds = emptyMap(),
        )
        val folder = resolvePlaybackLink(parsePlaybackLink(hardcoded)!!, targets) as ResolvedPlayback.LocalFolder
        assertEquals(key, folder.key)
        assertTrue(folder.play)
        assertNull(resolvePlaybackLink(PlaybackLink.Folder("missing", true), targets))
        assertNull(resolvePlaybackLink(PlaybackLink.Playlist("missing", true), targets))
        val playlist = resolvePlaybackLink(parsePlaybackLink("nava://playlist/p1")!!, targets) as ResolvedPlayback.Playlist
        assertEquals("p1", playlist.id)
        assertEquals(false, playlist.play)
        val group = resolvePlaybackLink(PlaybackLink.Folder("chat:4", true), targets) as ResolvedPlayback.TelegramGroup
        assertEquals("chat:4", group.key)
        assertNull(parsePlaybackLink("https://example/folder/a?play=1"))
        assertNull(parsePlaybackLink("nava://other/a?play=1"))
    }
}
