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