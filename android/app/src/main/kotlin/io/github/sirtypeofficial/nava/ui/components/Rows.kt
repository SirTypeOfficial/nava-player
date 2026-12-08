// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.sirtypeofficial.nava.settings.accessibilitySwipeActions
import io.github.sirtypeofficial.nava.settings.rowSwipeActive
import io.github.sirtypeofficial.nava.settings.songSwipeGesturesEnabled
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.designsystem.NavaRadius
import io.github.sirtypeofficial.nava.local.shizukuPlaybackBlocked
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.ui.format.formatClock
import io.github.sirtypeofficial.nava.ui.format.isolate

@Composable
fun ArtworkPlaceholder(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    corner: Dp = NavaRadius.medium,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(LocalNavaTokens.current.colors.elevated),
        contentAlignment = Alignment.Center,
    ) {
        NavaMark(
            modifier = Modifier
                .fillMaxSize(0.72f)
                .graphicsLayer { alpha = 0.4f },
            contentDescription = contentDescription,
        )
    }
}

val LocalShizukuPlaybackReady = compositionLocalOf { true }

@Composable
fun trackSourceLabel(kind: SourceKind, documentUri: String? = null): String? {
    if (shizukuPlaybackBlocked(documentUri, LocalShizukuPlaybackReady.current)) {
        return stringResource(R.string.shizuku_start_to_play)
    }
    return when (kind) {
        SourceKind.Telegram -> stringResource(R.string.source_telegram)
        SourceKind.TelegramDownloaded -> stringResource(R.string.source_telegram_downloaded)
        else -> null
    }
}

internal const val ROW_ARTWORK_TAG = "row_artwork"
internal const val ROW_ARTWORK_PLACEHOLDER_TAG = "row_artwork_placeholder"

/** Width of the window, used for a full-bleed cover. Zero becomes the row default. */
@Composable
internal fun screenArtworkTarget(): Dp {
    val width = LocalWindowInfo.current.containerSize.width
    return with(LocalDensity.current) { width.toDp() }
}

@Composable
fun AlbumArt(
    albumId: Long?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    corner: Dp = NavaRadius.medium,
    mediaStoreId: Long? = null,
    clip: Boolean = true,
    target: Dp = NavaSpacing.touch,
) {
    val edgePx = artworkDecodeEdge(with(LocalDensity.current) { target.roundToPx() })
    val request = rowArtworkRequest(albumId, mediaStoreId, edgePx)
    if (request == null) {
        ArtworkPlaceholder(
            modifier.testTag(ROW_ARTWORK_PLACEHOLDER_TAG),
            contentDescription,
            corner,
        )
        return
    }
    val context = LocalContext.current
    val model = remember(request) {
        ImageRequest.Builder(context)
            .data(request)
            .size(request.edgePx)
            .memoryCacheKey(songArtworkCacheKey(request.mediaStoreId, request.albumId, request.edgePx))
            .crossfade(false)
            .build()
    }
    val painter = rememberAsyncImagePainter(model = model)
    val state = painter.state.collectAsState().value
    val shape = if (clip) RoundedCornerShape(corner) else RectangleShape
    val framed = modifier.clip(shape).testTag(ROW_ARTWORK_TAG)
    when (state) {
        is AsyncImagePainter.State.Success -> Image(
            painter = painter,
            contentDescription = contentDescription,
            modifier = framed,
            contentScale = ContentScale.Crop,
        )
        is AsyncImagePainter.State.Error -> ArtworkPlaceholder(
            framed,
            contentDescription,
            corner,
        )
        else -> Box(framed.background(LocalNavaTokens.current.colors.elevated))
    }
}

@Composable
fun TrackRow(
    title: String,
    artist: String,
    durationMs: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    trackNumber: Int? = null,
    trailing: @Composable (() -> Unit)? = null,
    albumId: Long? = null,
    sourceLabel: String? = null,
    mediaStoreId: Long? = null,
    onLongClick: (() -> Unit)? = null,
    swipe: SongSwipeTarget? = null,
) {
    val activeSwipe = swipe
    val activeController = LocalSongSwipe.current
    val marked = modifier.nowPlayingHighlight(selected)
    if (
        activeSwipe != null &&
        activeController != null &&
        songSwipeGesturesEnabled(activeSwipe.reorderMode, activeSwipe.inQueue) &&
        rowSwipeActive(activeController.settings)
    ) {
        val swipeActions = accessibilitySwipeActions(activeController.settings).map { action ->
            CustomAccessibilityAction(swipeActionLabel(action)) {
                activeController.perform(activeSwipe, action)
                true
            }
        }
        SongSwipeBox(
            settings = activeController.settings,
            onAction = { activeController.perform(activeSwipe, it) },
            modifier = marked,
        ) {
            TrackRowContent(
                title = title,
                artist = artist,
                durationMs = durationMs,
                onClick = onClick,
                trackNumber = trackNumber,
                trailing = trailing,
                albumId = albumId,
                sourceLabel = sourceLabel,
                mediaStoreId = mediaStoreId,
                onLongClick = onLongClick,
                extraActions = swipeActions,
                selected = selected,
            )
        }
    } else {
        TrackRowContent(
            title = title,
            artist = artist,
            durationMs = durationMs,
            onClick = onClick,
            modifier = marked,
            trackNumber = trackNumber,
            trailing = trailing,
            albumId = albumId,
            sourceLabel = sourceLabel,
            mediaStoreId = mediaStoreId,
            onLongClick = onLongClick,
            selected = selected,
        )
    }
}

@Composable
private fun TrackRowContent(
    title: String,
    artist: String,
    durationMs: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trackNumber: Int? = null,
    trailing: @Composable (() -> Unit)? = null,
    albumId: Long? = null,
    sourceLabel: String? = null,
    mediaStoreId: Long? = null,
    onLongClick: (() -> Unit)? = null,
    extraActions: List<CustomAccessibilityAction> = emptyList(),
    selected: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .navaPress(interaction)
                .semantics(mergeDescendants = true) {
                    // Compose maps SemanticsProperties.Selected to AccessibilityNodeInfo.isSelected
                    // only when the role is Tab. Button maps it to checked, so UiAutomator stays false.
                    role = if (selected) Role.Tab else Role.Button
                    this.selected = selected
                    if (extraActions.isNotEmpty()) customActions = extraActions
                }
                .then(
                    if (onLongClick == null) {
                        Modifier.clickable(interactionSource = interaction, onClick = onClick)
                    } else {
                        Modifier.combinedClickable(
                            interactionSource = interaction,
                            onClick = onClick,
                            onLongClick = onLongClick,
                        )
                    },
                )
                .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
        ) {
        if (trackNumber != null) {
            Text(
                text = "\u2066$trackNumber\u2069",
                modifier = Modifier.widthIn(min = NavaSpacing.xl),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        AlbumArt(
            albumId,
            Modifier.size(NavaSpacing.touch),
            corner = LocalNavaShapes.current.small,
            mediaStoreId = mediaStoreId,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = isolate(title),
                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = isolate(artist),
                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!sourceLabel.isNullOrBlank()) {
                Text(
                    text = sourceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (durationMs != null) {
            val durationLabel = remember(durationMs) { formatClock(durationMs) }
            Text(
                text = durationLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        }
        if (trailing != null) {
            Box(Modifier.padding(end = NavaSpacing.sm)) { trailing() }
        }
    }
}
