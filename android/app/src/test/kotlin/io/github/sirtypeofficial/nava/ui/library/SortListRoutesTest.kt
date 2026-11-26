// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.library.ListSortField
import io.github.sirtypeofficial.nava.library.ListSortKeys
import io.github.sirtypeofficial.nava.library.storageKey
import io.github.sirtypeofficial.nava.settings.SongSortField
import io.github.sirtypeofficial.nava.settings.storageKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SortListRoutesTest {
    @Test
    fun everyListRouteHasItsOwnSortKey() {
        val routes = sortableListRoutes()
        routes.forEach { route ->
            assertNotNull(route, sortKeyForListRoute(route))
        }
        assertEquals(ListSortKeys.SONGS, sortKeyForListRoute("library/songs"))
        assertEquals("songs", ListSortKeys.SONGS)
        assertEquals(ListSortKeys.ALBUMS, sortKeyForListRoute("library/albums"))
        assertEquals(ListSortKeys.ARTISTS, sortKeyForListRoute("library/artists"))
        assertEquals(ListSortKeys.FOLDERS, sortKeyForListRoute("library/folders"))
        assertEquals(ListSortKeys.FOLDERS, sortKeyForListRoute("folders"))
        assertEquals(ListSortKeys.PLAYLISTS, sortKeyForListRoute("library/playlists"))
        assertEquals("album:abc", sortKeyForListRoute("album/abc"))
        assertEquals("artist:abc", sortKeyForListRoute("artist/abc"))
        assertEquals("playlist:one", sortKeyForListRoute("playlist/user/one"))
        assertEquals("playlist:two", sortKeyForListRoute("playlist/user/two"))
        assertNotEquals(
            sortKeyForListRoute("playlist/user/one"),
            sortKeyForListRoute("playlist/user/two"),
        )
        assertEquals("playlist:a/b", sortKeyForListRoute("playlist/user/a%2Fb?play=true"))
        assertEquals("smart:recently_played", sortKeyForListRoute("playlist/smart/recently_played"))
        assertEquals("folder:Music/Rock", sortKeyForListRoute("folder/Music/Rock?play=1"))
        assertNull(sortKeyForListRoute("playlist/smart/not-a-list"))
        assertNull(sortKeyForListRoute("library/telegram/group/1"))
        SongSortField.entries.forEach { field ->
            assertEquals(field.storageKey(), ListSortField.valueOf(field.name).storageKey())
        }
    }
}
