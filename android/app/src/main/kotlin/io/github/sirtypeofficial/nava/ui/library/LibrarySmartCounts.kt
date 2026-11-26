// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.ui.playlist.SmartList
import io.github.sirtypeofficial.nava.ui.playlist.SmartPlaylistSource
import io.github.sirtypeofficial.nava.ui.playlist.smartPageCount

/**
 * Counts for the hub rows that open a smart list. Each number is [smartPageCount] of the
 * same [SmartPlaylistSource.rows] call the list page renders.
 */
data class AlignedSmartCounts(
    val liked: Int,
    val recentlyPlayed: Int,
    val recentlyAdded: Int,
    val mostPlayed: Int,
    val recentlyPicked: Int,
)

suspend fun alignedSmartCounts(source: SmartPlaylistSource): AlignedSmartCounts = AlignedSmartCounts(
    liked = smartPageCount(source.rows(SmartList.Favorites)),
    recentlyPlayed = smartPageCount(source.rows(SmartList.RecentlyPlayed)),
    recentlyAdded = smartPageCount(source.rows(SmartList.RecentlyAdded)),
    mostPlayed = smartPageCount(source.rows(SmartList.MostPlayed)),
    recentlyPicked = smartPageCount(source.rows(SmartList.RecentlyPicked)),
)
