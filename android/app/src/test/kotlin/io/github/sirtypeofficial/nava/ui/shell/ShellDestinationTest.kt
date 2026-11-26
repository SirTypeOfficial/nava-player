// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import io.github.sirtypeofficial.nava.ui.components.glassBlurSupported
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShellDestinationTest {
    @Test
    fun pillDestinationsAreHomeLibraryAndFolders() {
        assertEquals(listOf(ShellTab.Home, ShellTab.Library, ShellTab.Folders), shellTabs())
        assertFalse(shellTabs().any { it.route == SHELL_SEARCH_ROUTE })
    }

    @Test
    fun routesSelectTheMatchingDestination() {
        assertEquals(ShellTab.Home, shellTabFor(null))
        assertEquals(ShellTab.Home, shellTabFor("home"))
        assertEquals(ShellTab.Library, shellTabFor("library"))
        assertEquals(ShellTab.Library, shellTabFor("library/songs"))
        assertEquals(ShellTab.Library, shellTabFor("library/albums"))
        assertEquals(ShellTab.Library, shellTabFor("library/artists"))
        assertEquals(ShellTab.Library, shellTabFor("library/folders"))
        assertEquals(ShellTab.Library, shellTabFor("library/playlists"))
        assertEquals(ShellTab.Library, shellTabFor("library/tab/Songs"))
        assertEquals(ShellTab.Library, shellTabFor("album/1"))
        assertEquals(ShellTab.Library, shellTabFor("artist/1"))
        assertEquals(ShellTab.Library, shellTabFor("playlist/user/1"))
        assertEquals(ShellTab.Folders, shellTabFor("folders"))
        assertEquals(ShellTab.Folders, shellTabFor("folder/Music"))
        assertEquals(ShellTab.Folders, shellTabFor("library/telegram"))
        assertEquals(ShellTab.Folders, shellTabFor("library/telegram/group/1"))
        assertNull(shellTabFor("search"))
        assertNull(shellTabFor("settings"))
        assertNull(shellTabFor("settings/telegram"))
        assertNull(shellTabFor("now"))
    }

    @Test
    fun stackOwnerIsTheTabRootUnderTheCurrentScreen() {
        assertEquals(ShellTab.Home.route, shellStackOwner(listOf("home", "album/1")))
        assertEquals(ShellTab.Home, activeShellTab(listOf("home", "album/1")))
        assertEquals(ShellTab.Library.route, shellStackOwner(listOf("home", "library", "artist/1")))
        assertEquals(ShellTab.Library, activeShellTab(listOf("home", "library", "artist/1")))
        assertEquals(ShellTab.Folders.route, shellStackOwner(listOf("home", "folders", "folder/Music")))
        assertEquals(ShellTab.Home.route, shellStackOwner(listOf("home", "search", "album/1")))
        assertEquals(ShellTab.Home, activeShellTab(listOf("home", "search")))
        assertEquals(ShellTab.Library.route, shellStackOwner(listOf("home", "library", "search")))
        assertEquals(ShellTab.Home.route, shellStackOwner(listOf(SHELL_SEARCH_ROUTE)))
        assertFalse(shellRootRoute(SHELL_SEARCH_ROUTE))
        assertEquals(ShellTab.Home.route, shellStackOwner(emptyList()))
    }

    @Test
    fun searchIsSeparateFromThePill() {
        assertTrue(shellSearchSelected("search"))
        assertTrue(shellSearchSelected("search/recent"))
        assertFalse(shellSearchSelected("home"))
        assertFalse(shellSearchSelected("settings"))
    }

    @Test
    fun glassBlurStartsAtApi31() {
        assertFalse(glassBlurSupported(30))
        assertTrue(glassBlurSupported(31))
    }
}