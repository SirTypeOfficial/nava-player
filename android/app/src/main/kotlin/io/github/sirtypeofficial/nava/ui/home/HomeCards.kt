// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package io.github.sirtypeofficial.nava.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaRadius
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.ui.components.MotionPressMs
import io.github.sirtypeofficial.nava.ui.library.creditLabel
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.library.HomeItem
import io.github.sirtypeofficial.nava.library.HomeShelf
import io.github.sirtypeofficial.nava.library.HomeShelfKind
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.ui.components.AlbumArt
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.playlist.LocalSongActions
import io.github.sirtypeofficial.nava.ui.playlist.SmartList
import io.github.sirtypeofficial.nava.ui.playlist.smartTitle

private val cardWidth = 168.dp
private val shape = RoundedCornerShape(NavaRadius.small)
private val jumpShape = RoundedCornerShape(6.dp)
private val jumpArt = 56.dp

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
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = shelfTitle(shelf),
            modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
            style = MaterialTheme.typography.titleLarge,
        )
        if (shelf.kind == HomeShelfKind.JumpBackIn) {
            JumpGrid(shelf, reduced, onAlbum, onPlaylist, onSmart)
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = NavaSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
            ) {
                items(shelf.items, key = { it.key }, contentType = { _ -> "home-card" }) { item ->
                    when (item) {
                        is HomeItem.Track -> TrackCard(
                            item = item,
                            reduced = reduced,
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
                    }
                }
            }
        }
    }
}

@Composable
private fun JumpGrid(
    shelf: HomeShelf,
    reduced: Boolean,
    onAlbum: (String) -> Unit,
    onPlaylist: (String) -> Unit,
    onSmart: (SmartList) -> Unit,
) {
    val shown = shelf.items.take(JUMP_BACK_CAP)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NavaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(NavaSpacing.sm),
    ) {
        jumpBackPairs(shown.size).forEach { range ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NavaSpacing.sm),
            ) {
                for (index in range) {
                    CompactCard(
                        item = shown[index],
                        reduced = reduced,
                        modifier = Modifier.weight(1f),
                        onAlbum = onAlbum,
                        onPlaylist = onPlaylist,
                        onSmart = onSmart,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactCard(
    item: HomeItem,
    reduced: Boolean,
    modifier: Modifier,
    onAlbum: (String) -> Unit,
    onPlaylist: (String) -> Unit,
    onSmart: (SmartList) -> Unit,
) {
    val title = itemTitle(item)
    val description = stringResource(R.string.home_open_cd, title)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(
                reduced,
                description,
                onClick = { open(item, onAlbum, onPlaylist, onSmart) },
                clipShape = jumpShape,
            )
            .clip(jumpShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(item.artwork(), Modifier.size(jumpArt), corner = 0.dp)
        Text(
            text = isolate(title),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = NavaSpacing.sm, vertical = NavaSpacing.xs),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun TrackCard(
    item: HomeItem.Track,
    reduced: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
) {
    var open by remember(item.key) { mutableStateOf(false) }
    val description = stringResource(R.string.home_play_cd, item.title)
    val actions = LocalSongActions.current
    val favorite = actions?.isFavorite(item.clusterKey)
    Column(modifier = Modifier.width(cardWidth)) {
        AlbumArt(
            item.mediaStoreAlbumId,
            Modifier
                .size(cardWidth)
                .pressScale(reduced, description, onClick = onClick, onLongClick = { open = true }),
            corner = NavaRadius.small,
        )
        Text(
            text = isolate(item.title),
            modifier = Modifier.padding(top = NavaSpacing.xs),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = isolate(item.subtitle.ifBlank { stringResource(R.string.unknown_artist) }),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_play_next)) },
                onClick = {
                    open = false
                    onPlayNext()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_add_to_queue)) },
                onClick = {
                    open = false
                    onAddToQueue()
                },
            )
            if (actions != null) {
                DropdownMenuItem(
                    text = {
                        Text(stringResource(if (favorite == true) R.string.action_unfavorite else R.string.action_favorite))
                    },
                    leadingIcon = {
                        Icon(
                            if (favorite == true) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        open = false
                        val source = if (item.telegram) FavoriteSource.Telegram else FavoriteSource.Local
                        actions.toggle(item.clusterKey, source)
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_add_to_playlist)) },
                    onClick = {
                        open = false
                        actions.open(CopyId(item.copyId))
                    },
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
    Column(modifier = Modifier.width(cardWidth)) {
        AlbumArt(
            albumId,
            Modifier.size(cardWidth).pressScale(reduced, description, onClick),
            corner = NavaRadius.small,
        )
        Text(
            text = isolate(title),
            modifier = Modifier.padding(top = NavaSpacing.xs),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )
        if (subtitle != null) {
            Text(
                text = isolate(subtitle.ifBlank { stringResource(R.string.unknown_artist) }),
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
private fun shelfTitle(shelf: HomeShelf): String = when (shelf.kind) {
    HomeShelfKind.JumpBackIn -> stringResource(R.string.home_jump_back)
    HomeShelfKind.RecentlyPlayed -> stringResource(R.string.playlist_recently_played)
    HomeShelfKind.MostPlayed -> stringResource(R.string.playlist_most_played)
    HomeShelfKind.RecentlyAdded -> stringResource(R.string.playlist_recently_added)
    HomeShelfKind.Favorites -> stringResource(R.string.playlist_favorites)
    HomeShelfKind.Playlists -> stringResource(R.string.playlist_section_yours)
    HomeShelfKind.Mixes -> stringResource(R.string.home_for_you)
}

@Composable
private fun itemTitle(item: HomeItem): String = when (item) {
    is HomeItem.Track -> item.title
    is HomeItem.Album -> item.title
    is HomeItem.Playlist -> playlistTitle(item)
    is HomeItem.Mix -> stringResource(R.string.home_daily_mix)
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
    }
}

private fun HomeItem.artwork(): Long? = when (this) {
    is HomeItem.Track -> mediaStoreAlbumId
    is HomeItem.Album -> mediaStoreAlbumId
    is HomeItem.Playlist -> mediaStoreAlbumId
    is HomeItem.Mix -> mediaStoreAlbumId
}

@Composable
private fun Modifier.pressScale(
    reduced: Boolean,
    description: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    clipShape: Shape = shape,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (reduced || !pressed) 1f else 0.96f,
        animationSpec = if (reduced) snap() else tween(durationMillis = MotionPressMs),
        label = "home-press",
    )
    return this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .clip(clipShape)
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
