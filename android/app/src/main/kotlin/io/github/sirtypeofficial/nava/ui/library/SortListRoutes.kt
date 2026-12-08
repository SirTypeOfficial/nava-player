// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.library.ListSortKeys
import io.github.sirtypeofficial.nava.ui.playlist.SmartList

fun LibrarySection.sortKey(): String = when (this) {
    LibrarySection.Songs -> ListSortKeys.SONGS
    LibrarySection.Albums -> ListSortKeys.ALBUMS
    LibrarySection.Artists -> ListSortKeys.ARTISTS
    LibrarySection.Folders -> ListSortKeys.FOLDERS
    LibrarySection.Playlists -> ListSortKeys.PLAYLISTS
}

/**
 * Persistence key for a list route, or null when that route is not a sortable list.
 * Query strings are ignored. Path segments are percent-decoded.
 */
fun sortKeyForListRoute(route: String): String? {
    val path = route.substringBefore('?')
    return when {
        path == "library/songs" || path == "songs" -> ListSortKeys.SONGS
        path == "library/albums" -> ListSortKeys.ALBUMS
        path == "library/artists" -> ListSortKeys.ARTISTS
        path == "library/folders" || path == "folders" -> ListSortKeys.FOLDERS
        path == "library/playlists" -> ListSortKeys.PLAYLISTS
        path.startsWith("album/") -> ListSortKeys.album(decodeRoute(path.removePrefix("album/")))
        path.startsWith("artist/") -> ListSortKeys.artist(decodeRoute(path.removePrefix("artist/")))
        path.startsWith("playlist/user/") -> ListSortKeys.playlist(decodeRoute(path.removePrefix("playlist/user/")))
        path.startsWith("playlist/smart/") -> {
            val kind = path.removePrefix("playlist/smart/")
            if (SmartList.fromRoute(kind) == null) null else ListSortKeys.smart(kind)
        }
        path.startsWith("folder/") -> ListSortKeys.folder(decodeRoute(path.removePrefix("folder/")))
        else -> null
    }
}

/** Every list route that shows the sort sheet. */
fun sortableListRoutes(): List<String> = buildList {
    addAll(registeredLibraryListRoutes())
    add("folders")
    add("album/id")
    add("artist/id")
    add("playlist/user/id")
    SmartList.entries.forEach { add("playlist/smart/${it.route}") }
    add("folder/Music/Rock")
}

private fun decodeRoute(value: String): String = java.net.URLDecoder.decode(value, Charsets.UTF_8.name())
