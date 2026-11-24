// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.ui.components.rememberTrackOpen
import io.github.sirtypeofficial.nava.ui.components.toContextRequest

@Composable
fun rememberLibraryTrackOpen(
    row: LibraryRow,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
): () -> Unit {
    val actions = LocalSongActions.current
    val clusterKey = row.copy.clusterId?.value ?: row.copy.id.value
    val source = if (row.copy.source == SourceKind.Telegram) FavoriteSource.Telegram else FavoriteSource.Local
    val request = row.toContextRequest(
        favorite = actions?.isFavorite(clusterKey) == true,
        onPlayNext = onPlayNext,
        onAddToQueue = onAddToQueue,
        onAddToPlaylist = actions?.let { controller -> { controller.open(row.copy.id) } },
        onFavorite = actions?.let { controller -> { controller.toggle(clusterKey, source) } },
    )
    return rememberTrackOpen(request)
}

@Composable
internal fun smartTitle(list: SmartList): String = stringResource(list.titleRes())

internal fun SmartList.titleRes(): Int = when (this) {
    SmartList.Favorites -> R.string.playlist_favorites
    SmartList.RecentlyPlayed -> R.string.playlist_recently_played
    SmartList.MostPlayed -> R.string.playlist_most_played
    SmartList.RecentlyPicked -> R.string.search_recently_picked
    SmartList.RecentlyAdded -> R.string.playlist_recently_added
    SmartList.NeverPlayed -> R.string.playlist_never_played
}

internal fun SmartList.emptyTitleRes(): Int = when (this) {
    SmartList.Favorites -> R.string.empty_favorites_title
    SmartList.RecentlyPlayed -> R.string.empty_recent_title
    SmartList.MostPlayed -> R.string.empty_most_title
    SmartList.RecentlyPicked -> R.string.empty_picked_title
    SmartList.RecentlyAdded -> R.string.empty_added_title
    SmartList.NeverPlayed -> R.string.empty_never_title
}

internal fun SmartList.emptyBodyRes(): Int = when (this) {
    SmartList.Favorites -> R.string.empty_favorites_body
    SmartList.RecentlyPlayed -> R.string.empty_recent_body
    SmartList.MostPlayed -> R.string.empty_most_body
    SmartList.RecentlyPicked -> R.string.empty_picked_body
    SmartList.RecentlyAdded -> R.string.empty_added_body
    SmartList.NeverPlayed -> R.string.empty_never_body
}
