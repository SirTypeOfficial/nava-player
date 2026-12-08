// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.annotation.StringRes
import io.github.sirtypeofficial.nava.R

/** One list page opened from the Library hub. There is no tabbed library screen. */
enum class LibrarySection(
    val route: String,
    @StringRes val titleRes: Int,
) {
    Songs("songs", R.string.library_tab_songs),
    Albums("albums", R.string.library_tab_albums),
    Artists("artists", R.string.library_tab_artists),
    Folders("folders", R.string.library_tab_folders),
    Playlists("playlists", R.string.library_tab_playlists),
    ;

    companion object {
        fun fromRoute(value: String?): LibrarySection? = entries.firstOrNull { it.route == value }
    }
}

fun libraryListRoute(section: LibrarySection): String = "library/${section.route}"

fun registeredLibraryListRoutes(): List<String> = LibrarySection.entries.map(::libraryListRoute)

/** The removed Songs/Albums/Artists/Folders/Playlists tab destination. */
fun isLegacyLibraryTabRoute(route: String?): Boolean {
    if (route == null) return false
    return route == "library/tab/{tab}" || route.startsWith("library/tab/")
}
