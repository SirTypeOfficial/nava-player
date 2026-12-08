// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.library.SmartPlaylistRow
import io.github.sirtypeofficial.nava.ui.playlist.SmartList
import io.github.sirtypeofficial.nava.ui.playlist.SmartPlaylistSource

/** Fixed smart-list sizes. Each call returns a fresh list of that length, same as a repository read. */
internal class CountingSmartLists(
    private val counts: Map<SmartList, Int>,
) : SmartPlaylistSource {
    constructor(
        favorites: Int = 0,
        recentlyPlayed: Int = 0,
        recentlyAdded: Int = 0,
        mostPlayed: Int = 0,
        recentlyPicked: Int = 0,
    ) : this(
        mapOf(
            SmartList.Favorites to favorites,
            SmartList.RecentlyPlayed to recentlyPlayed,
            SmartList.RecentlyAdded to recentlyAdded,
            SmartList.MostPlayed to mostPlayed,
            SmartList.RecentlyPicked to recentlyPicked,
        ),
    )

    override suspend fun rows(list: SmartList): List<SmartPlaylistRow> =
        List(counts[list] ?: 0) { index ->
            SmartPlaylistRow(
                clusterKey = "${list.route}-$index",
                copyId = "${list.route}-$index",
                title = list.route,
                addedAtMs = index.toLong(),
                sourceKind = "local",
                playCount = 1,
                lastPlayedAtMs = 1L,
                favoritedAtMs = null,
            )
        }
}
