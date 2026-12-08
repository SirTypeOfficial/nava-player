// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import io.github.sirtypeofficial.nava.library.SMART_LIST_SCREEN_LIMIT
import io.github.sirtypeofficial.nava.library.SmartPlaylistRow
import io.github.sirtypeofficial.nava.library.SmartPlaylists

enum class SmartList(val route: String) {
    Favorites("favorites"),
    RecentlyPlayed("recently_played"),
    MostPlayed("most_played"),
    RecentlyPicked("recently_picked"),
    RecentlyAdded("recently_added"),
    NeverPlayed("never_played"),
    ;

    companion object {
        fun fromRoute(value: String?): SmartList? = entries.firstOrNull { it.route == value }
    }
}

interface SmartPlaylistSource {
    suspend fun rows(list: SmartList): List<SmartPlaylistRow>
}

/** Hub badges and list pages both use this size of [SmartPlaylistSource.rows]. */
fun smartPageCount(rows: List<SmartPlaylistRow>): Int = rows.size

class RoomSmartPlaylistSource(
    private val smart: SmartPlaylists,
    private val picks: suspend () -> List<String> = { emptyList() },
) : SmartPlaylistSource {
    override suspend fun rows(list: SmartList): List<SmartPlaylistRow> = when (list) {
        SmartList.Favorites -> smart.favorites()
        SmartList.RecentlyPlayed -> smart.recentlyPlayed(SMART_LIST_SCREEN_LIMIT)
        SmartList.MostPlayed -> smart.mostPlayed(SMART_LIST_SCREEN_LIMIT)
        SmartList.RecentlyPicked -> smart.recentlyPicked(picks())
        SmartList.RecentlyAdded -> smart.recentlyAdded(SMART_LIST_SCREEN_LIMIT)
        SmartList.NeverPlayed -> smart.neverPlayed()
    }
}
