// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.library.PlaybackLink
import io.github.sirtypeofficial.nava.library.PlaybackTargets
import io.github.sirtypeofficial.nava.library.ResolvedPlayback
import io.github.sirtypeofficial.nava.library.parsePlaybackLink
import io.github.sirtypeofficial.nava.library.resolvePlaybackLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryRoutesTest {
    @Test
    fun listRoutesDoNotRestoreTheOldTabs() {
        val routes = registeredLibraryListRoutes()
        assertEquals(
            listOf(
                "library/songs",
                "library/albums",
                "library/artists",
                "library/folders",
                "library/playlists",
            ),
            routes,
        )
        assertTrue(routes.none(::isLegacyLibraryTabRoute))
        assertTrue(isLegacyLibraryTabRoute("library/tab/Songs"))
        assertTrue(isLegacyLibraryTabRoute("library/tab/{tab}"))
        assertEquals(LibrarySection.Songs, LibrarySection.fromRoute("songs"))
        assertNull(LibrarySection.fromRoute("Songs"))
    }

    @Test
    fun folderAndPlaylistDeepLinksStillResolve() {
        val folder = parsePlaybackLink("nava://folder/Music%2FRock?play=1")
        assertTrue(folder is PlaybackLink.Folder)
        val folderLink = folder as PlaybackLink.Folder
        assertEquals("Music/Rock", folderLink.key)
        assertTrue(folderLink.play)
        val playlist = parsePlaybackLink("nava://playlist/p1?play=1")
        assertTrue(playlist is PlaybackLink.Playlist)
        val resolved = resolvePlaybackLink(
            playlist as PlaybackLink.Playlist,
            PlaybackTargets(
                localFolders = emptySet(),
                telegramGroups = emptySet(),
                playlistIds = setOf("p1"),
                pinnedKinds = emptyMap(),
            ),
        )
        assertTrue(resolved is ResolvedPlayback.Playlist)
        assertEquals("p1", (resolved as ResolvedPlayback.Playlist).id)
        assertTrue(resolved.play)
    }
}
