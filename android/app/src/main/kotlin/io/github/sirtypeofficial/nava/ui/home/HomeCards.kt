// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package io.github.sirtypeofficial.nava.ui.home

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Shape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import io.github.sirtypeofficial.nava.ui.components.navaPress
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.HomeVariant
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.LocalNavaSpacing
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.ui.library.PinnedFolderStrip
import io.github.sirtypeofficial.nava.ui.library.creditLabel
import io.github.sirtypeofficial.nava.ui.library.toCard
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.library.HomeItem
import io.github.sirtypeofficial.nava.library.HomeShelf
import io.github.sirtypeofficial.nava.library.HomeShelfKind
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.ui.components.AlbumArt
import io.github.sirtypeofficial.nava.ui.components.TrackFileFacts
import io.github.sirtypeofficial.nava.ui.components.TrackRowKind
import io.github.sirtypeofficial.nava.ui.components.rememberTrackOpen
import io.github.sirtypeofficial.nava.ui.components.trackContextRequest
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.playlist.LocalSongActions
import io.github.sirtypeofficial.nava.ui.playlist.SmartList
import io.github.sirtypeofficial.nava.ui.playlist.smartTitle

@Composable
internal fun HomeShelfBlock(
    shelf: HomeShelf,
    reduced: Boolean,
    onAlbum: (String) -> Unit,
    onPlaylist: (String) -> Unit,
    onSmart: (SmartList) -> Unit,
    onPlayTrack: (String, String) -> Unit,
    onPlayMix: (String) -> Unit,
    onPlayNext: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onOpenFolder: (HomeItem.Folder) -> Unit = {},
    onPlayFolder: (HomeItem.Folder, Boolean) -> Unit = { _, _ -> },
    onUnpinFolder: (HomeItem.Folder) -> Unit = {},
    onReorderFolders: (List<String>) -> Unit = {},
    onShortcutFolder: (HomeItem.Folder) -> Unit = {},
    onPlayResume: (String) -> Unit = {},
) {
    val spacing = LocalNavaSpacing.current
    if (shelf.kind == HomeShelfKind.ContinueListening) {
        val resume = shelf.items.filterIsInstance<HomeItem.Resume>().firstOrNull() ?: return
        if (!continueListeningVisible(isPlaying = false, resume = resume)) return
        ContinueCard(resume, reduced, onPlay = { onPlayResume(resume.key) })
        return
    }
    if (shelf.kind == HomeShelfKind.PinnedFolders) {
        Column(modifier = Modifier.fillMaxWidth().testTag("home_shelf_pinned")) {
            ShelfHeading(shelfTitle(shelf))
            val cards = shelf.items.filterIsInstance<HomeItem.Folder>()
            PinnedFolderStrip(
                cards = cards.map { it.toCard() },
                onOpen = { card -> cards.firstOrNull { it.folderKey == card.key }?.let(onOpenFolder) },
                onPlay = { card, shuffle ->
                    cards.firstOrNull { it.folderKey == card.key }?.let { onPlayFolder(it, shuffle) }
                },
                onUnpin = { card -> cards.firstOrNull { it.folderKey == card.key }?.let(onUnpinFolder) },
                onShortcut = { card -> cards.firstOrNull { it.folderKey == card.key }?.let(onShortcutFolder) },
                onReorder = onReorderFolders,
            )
        }
        return
    }
    val compactTracks = shelf.kind == HomeShelfKind.RecentlyPlayed
    Column(modifier = Modifier.fillMaxWidth().testTag("home_shelf_${shelf.key}")) {
        ShelfHeading(shelfTitle(shelf))
        LazyRow(
                contentPadding = PaddingValues(horizontal = spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                items(shelf.items, key = { it.key }, contentType = { _ -> "home-card" }) { item ->
                    when (item) {
                        is HomeItem.Track -> TrackCard(
                            item = item,
                            reduced = reduced,
                            compact = compactTracks,
                            onClick = { onPlayTrack(shelf.key, item.copyId) },
                            onPlayNext = { onPlayNext(item.copyId) },
                            onAddToQueue = { onAddToQueue(item.copyId) },
                        )
                        is HomeItem.Album -> ArtCard(
                            title = item.title.ifBlank { stringResource(R.string.unknown_album) },
                            subtitle = item.subtitle.orEmpty().ifBlank { stringResource(R.string.unknown_artist) },
                            albumId = item.mediaStoreAlbumId,
                            reduced = reduced,
                            description = stringResource(R.string.home_open_cd, item.title),
                            onClick = { onAlbum(item.albumId) },
                        )
                        is HomeItem.Playlist -> PlaylistCard(item, reduced, onPlaylist, onSmart)
                        is HomeItem.Mix -> MixCard(item, reduced, onPlayMix)
                        is HomeItem.Folder -> Unit
                        is HomeItem.Resume -> Unit
                    }
                }
            }
        }
    }

@Composable
private fun ShelfHeading(title: String) {
    val spacing = LocalNavaSpacing.current
    Text(
        text = title,
        modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.xs),
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun TrackCard(
    item: HomeItem.Track,
    reduced: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
) {
    val title = item.title.ifBlank { stringResource(R.string.unknown_title) }
    val description = stringResource(R.string.home_play_cd, title)
    val actions = LocalSongActions.current
    val telegram = item.telegram
    val favoriteSource = if (telegram) FavoriteSource.Telegram else FavoriteSource.Local
    val openSong = rememberTrackOpen(
        trackContextRequest(
            title = title,
            artist = item.subtitle,
            copyId = item.copyId,
            kind = if (telegram) TrackRowKind.TelegramRemote else TrackRowKind.Local,
            favorite = actions?.isFavorite(item.clusterKey) == true,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            mediaStoreAlbumId = item.mediaStoreAlbumId,
            hasAlbum = !item.albumLibraryId.isNullOrBlank(),
            hasArtist = !item.artistLibraryId.isNullOrBlank(),
            file = TrackFileFacts(
                locationIsChat = telegram,
                source = if (telegram) SourceKind.Telegram else SourceKind.MediaStore,
            ),
            albumLibraryId = item.albumLibraryId,
            artistLibraryId = item.artistLibraryId,
            onAddToPlaylist = actions?.let { controller -> { controller.open(CopyId(item.copyId)) } },
            onFavorite = actions?.let { controller -> { controller.toggle(item.clusterKey, favoriteSource) } },
        ),
    )
    val home = LocalNavaTokens.current.home
    val spacing = LocalNavaSpacing.current
    val artCorner = LocalNavaShapes.current.small
    if (compact) {
        Row(
            modifier = Modifier
                .width(home.trackRowWidth)
                .heightIn(min = home.rowMin)
                .testTag("home_compact_track")
                .pressScale(
                    reduced,
                    description,
                    onClick = onClick,
                    onLongClick = openSong,
                    clipShape = RoundedCornerShape(artCorner),
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArt(
                item.mediaStoreAlbumId,
                Modifier.size(home.rowArt),
                corner = artCorner,
                mediaStoreId = item.mediaStoreId,
                contentDescription = null,
                target = home.rowArt,
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = spacing.sm),
            ) {
                Text(
                    text = isolate(title),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (item.subtitle.isNotBlank()) {
                    Text(
                        text = isolate(item.subtitle),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    } else {
        Column(modifier = Modifier.width(home.card)) {
            AlbumArt(
                item.mediaStoreAlbumId,
                Modifier
                    .size(home.card)
                    .pressScale(reduced, description, onClick = onClick, onLongClick = openSong),
                corner = artCorner,
                mediaStoreId = item.mediaStoreId,
                contentDescription = null,
                target = home.card,
            )
            Text(
                text = isolate(title),
                modifier = Modifier.padding(top = spacing.xs),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = isolate(item.subtitle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ArtCard(
    title: String,
    subtitle: String?,
    albumId: Long?,
    reduced: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val home = LocalNavaTokens.current.home
    val spacing = LocalNavaSpacing.current
    Column(modifier = Modifier.width(home.card)) {
        AlbumArt(
            albumId,
            Modifier.size(home.card).pressScale(reduced, description, onClick),
            corner = LocalNavaShapes.current.small,
            contentDescription = null,
            target = home.card,
        )
        Text(
            text = isolate(title),
            modifier = Modifier.padding(top = spacing.xs),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )
        if (subtitle != null) {
            Text(
                text = isolate(subtitle),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlaylistCard(
    item: HomeItem.Playlist,
    reduced: Boolean,
    onPlaylist: (String) -> Unit,
    onSmart: (SmartList) -> Unit,
) {
    val title = playlistTitle(item)
    ArtCard(
        title = title,
        subtitle = null,
        albumId = item.mediaStoreAlbumId,
        reduced = reduced,
        description = stringResource(R.string.home_open_cd, title),
        onClick = { open(item, onAlbum = {}, onPlaylist = onPlaylist, onSmart = onSmart) },
    )
}

@Composable
private fun MixCard(
    item: HomeItem.Mix,
    reduced: Boolean,
    onPlayMix: (String) -> Unit,
) {
    val daily = stringResource(R.string.home_daily_mix)
    val description = stringResource(
        R.string.home_daily_mix_cd,
        creditLabel(item.artistName, stringResource(R.string.credits_unknown), stringResource(R.string.unknown_artist)),
    )
    ArtCard(
        title = daily,
        subtitle = creditLabel(item.artistName, stringResource(R.string.credits_unknown), stringResource(R.string.unknown_artist)),
        albumId = item.mediaStoreAlbumId,
        reduced = reduced,
        description = description,
        onClick = { onPlayMix(item.key) },
    )
}

@Composable
private fun ContinueCard(item: HomeItem.Resume, reduced: Boolean, onPlay: () -> Unit) {
    val tokens = LocalNavaTokens.current
    val spacing = LocalNavaSpacing.current
    val description = stringResource(R.string.home_continue_cd, item.title)
    val radius = if (tokens.variants.home == HomeVariant.Bento) tokens.shapes.xl else tokens.shapes.medium
    val shape = RoundedCornerShape(radius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.lg, vertical = spacing.xs)
            .heightIn(min = tokens.home.rowMin)
            .pressScale(reduced, description, onClick = onPlay, clipShape = shape)
            .background(tokens.colors.elevated)
            .testTag("home_shelf_continue")
            .padding(horizontal = spacing.sm, vertical = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        AlbumArt(
            albumId = item.mediaStoreAlbumId,
            modifier = Modifier.size(tokens.home.rowArt),
            contentDescription = null,
            corner = tokens.shapes.small,
            mediaStoreId = item.mediaStoreId,
            target = tokens.home.rowArt,
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_continue),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = isolate(item.title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = isolate(item.subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun shelfTitle(shelf: HomeShelf): String = when (shelf.kind) {
    HomeShelfKind.ContinueListening -> stringResource(R.string.home_continue)
    HomeShelfKind.RecentlyPlayed -> stringResource(R.string.playlist_recently_played)
    HomeShelfKind.NewFromTelegram -> stringResource(R.string.home_new_telegram)
    HomeShelfKind.MostPlayed -> stringResource(R.string.playlist_most_played)
    HomeShelfKind.RecentlyAdded -> stringResource(R.string.playlist_recently_added)
    HomeShelfKind.Mixes -> stringResource(R.string.home_top_artists)
    HomeShelfKind.NotHeard -> stringResource(R.string.home_not_heard)
    HomeShelfKind.PinnedFolders -> stringResource(R.string.library_pinned_section)
}

@Composable
private fun playlistTitle(item: HomeItem.Playlist): String {
    val smart = item.smartRoute?.let(SmartList::fromRoute)
    return if (smart != null) smartTitle(smart) else item.title
}

private fun open(
    item: HomeItem,
    onAlbum: (String) -> Unit,
    onPlaylist: (String) -> Unit,
    onSmart: (SmartList) -> Unit,
) {
    when (item) {
        is HomeItem.Album -> onAlbum(item.albumId)
        is HomeItem.Playlist -> {
            val smart = item.smartRoute?.let(SmartList::fromRoute)
            when {
                smart != null -> onSmart(smart)
                else -> item.playlistId?.let(onPlaylist)
            }
        }
        is HomeItem.Track -> Unit
        is HomeItem.Mix -> Unit
        is HomeItem.Folder -> Unit
        is HomeItem.Resume -> Unit
    }
}

@Composable
private fun Modifier.pressScale(
    reduced: Boolean,
    description: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    clipShape: Shape? = null,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed = if (reduced) this else this.navaPress(interaction)
    val clip = clipShape ?: RoundedCornerShape(LocalNavaShapes.current.small)
    return pressed
        .clip(clip)
        .semantics(mergeDescendants = true) {
            role = Role.Button
            contentDescription = description
        }
        .combinedClickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            onLongClick = onLongClick,
            onClick = onClick,
        )
}
