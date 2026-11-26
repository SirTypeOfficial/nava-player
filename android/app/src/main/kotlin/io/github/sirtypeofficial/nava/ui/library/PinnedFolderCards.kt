// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material3.Text
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.LocalNavaSpacing
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.library.HomeItem
import io.github.sirtypeofficial.nava.library.PinnedFolder
import io.github.sirtypeofficial.nava.library.PinnedFolderKind
import io.github.sirtypeofficial.nava.library.folderParentLine
import io.github.sirtypeofficial.nava.ui.components.AlbumArt
import io.github.sirtypeofficial.nava.ui.components.ArtworkPlaceholder
import io.github.sirtypeofficial.nava.ui.components.dragStep
import io.github.sirtypeofficial.nava.ui.components.reorderTarget
import io.github.sirtypeofficial.nava.ui.format.isolate
import kotlin.math.abs

data class PinnedCard(
    val key: String,
    val kind: PinnedFolderKind,
    val title: String,
    val albumIds: List<Long>,
    val songCount: Int = 0,
    val parentPath: String = "",
)

fun PinnedFolder.toCard(): PinnedCard = PinnedCard(
    key = key,
    kind = kind,
    title = displayName.ifBlank { key },
    albumIds = albumIds,
    songCount = songCount,
    parentPath = parentPath.ifBlank { folderParentLine(key) },
)

fun HomeItem.Folder.toCard(): PinnedCard = PinnedCard(
    key = folderKey,
    kind = kind,
    title = title,
    albumIds = albumIds,
    songCount = songCount,
    parentPath = parentPath,
)

@Composable
fun PinMenuItems(
    pinned: Boolean,
    onPin: () -> Unit,
    onUnpin: () -> Unit,
    onAddToHome: () -> Unit,
    onDismiss: () -> Unit,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    DropdownMenuItem(
        text = { Text(stringResource(if (pinned) R.string.action_unpin else R.string.action_pin)) },
        onClick = {
            onDismiss()
            if (pinned) onUnpin() else onPin()
        },
    )
    DropdownMenuItem(
        text = { Text(stringResource(R.string.action_add_to_home)) },
        onClick = {
            onDismiss()
            onAddToHome()
        },
    )
    if (onMoveUp != null) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_move_up)) },
            enabled = canMoveUp,
            onClick = {
                onDismiss()
                onMoveUp()
            },
        )
    }
    if (onMoveDown != null) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_move_down)) },
            enabled = canMoveDown,
            onClick = {
                onDismiss()
                onMoveDown()
            },
        )
    }
}

@Composable
fun PinnedFolderStrip(
    cards: List<PinnedCard>,
    onOpen: (PinnedCard) -> Unit,
    onPlay: (PinnedCard, Boolean) -> Unit,
    onUnpin: (PinnedCard) -> Unit,
    onShortcut: (PinnedCard) -> Unit,
    onReorder: (List<String>) -> Unit,
) {
    var order by remember { mutableStateOf(cards) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(cards) {
        if (!dragging) order = cards
    }
    val orderState = rememberUpdatedState(order)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current
    val moveUp = stringResource(R.string.action_move_up)
    val moveDown = stringResource(R.string.action_move_down)
    fun commit(next: List<PinnedCard>) {
        order = next
        onReorder(next.map { it.key })
    }
    fun shift(from: Int, to: Int): Boolean {
        val current = orderState.value
        val target = reorderTarget(from, to, current.size) ?: return false
        val next = current.toMutableList()
        val item = next.removeAt(from)
        next.add(target, item)
        commit(next)
        return true
    }
    val spacing = LocalNavaSpacing.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        itemsIndexed(order, key = { _, card -> card.key }) { index, card ->
            PinnedFolderCard(
                card = card,
                moveUpLabel = moveUp,
                moveDownLabel = moveDown,
                canMoveUp = index > 0,
                canMoveDown = index < order.lastIndex,
                onOpen = { onOpen(card) },
                onPlay = { onPlay(card, false) },
                onShuffle = { onPlay(card, true) },
                onUnpin = { onUnpin(card) },
                onShortcut = { onShortcut(card) },
                onMoveUp = { shift(index, index - 1) },
                onMoveDown = { shift(index, index + 1) },
                onDrag = { delta, width ->
                    val directed = if (rtl) -delta else delta
                    val step = dragStep(directed, width)
                    if (step != 0) {
                        val from = orderState.value.indexOfFirst { it.key == card.key }
                        if (from >= 0) shift(from, from + step)
                    }
                },
                onDragStart = {
                    dragging = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onDragEnd = { dragging = false },
            )
        }
    }
}

@Composable
private fun PinnedFolderCard(
    card: PinnedCard,
    moveUpLabel: String,
    moveDownLabel: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onUnpin: () -> Unit,
    onShortcut: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var width by remember { mutableStateOf(0f) }
    var dragOffset by remember { mutableStateOf(0f) }
    val openLabel = stringResource(R.string.home_open_cd, card.title)
    val home = LocalNavaTokens.current.home
    val spacing = LocalNavaSpacing.current
    Row(
        modifier = Modifier
            .width(home.pinnedRowWidth)
            .heightIn(min = home.rowMin)
            .onSizeChanged { width = it.width.toFloat() }
            .testTag("home_compact_pin")
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(moveUpLabel) {
                        if (!canMoveUp) false else {
                            onMoveUp()
                            true
                        }
                    },
                    CustomAccessibilityAction(moveDownLabel) {
                        if (!canMoveDown) false else {
                            onMoveDown()
                            true
                        }
                    },
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PinCollage(
            albumIds = card.albumIds,
            modifier = Modifier
                .size(home.rowMin)
                .pointerInput(card.key) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            dragOffset = 0f
                            onDragStart()
                        },
                        onDragEnd = {
                            dragOffset = 0f
                            onDragEnd()
                        },
                        onDragCancel = {
                            dragOffset = 0f
                            onDragEnd()
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            dragOffset += amount.x
                            val stepWidth = if (width > 0f) width else 1f
                            if (abs(dragOffset) >= stepWidth) {
                                onDrag(dragOffset, stepWidth)
                                dragOffset = 0f
                            }
                        },
                    )
                }
                .semantics { contentDescription = openLabel }
                .clickable(role = Role.Button, onClick = onOpen),
            description = openLabel,
        )
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = spacing.sm),
        ) {
            Text(
                text = isolate(card.title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (card.parentPath.isNotBlank()) {
                Text(
                    text = isolate(card.parentPath),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("folder_parent_${card.key}"),
                )
            }
            if (card.songCount > 0) {
                Text(
                    text = pluralStringResource(R.plurals.song_count, card.songCount, card.songCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPlay) {
                Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.cd_pinned_play, card.title))
            }
            IconButton(onClick = onShuffle) {
                Icon(Icons.Filled.Shuffle, contentDescription = stringResource(R.string.cd_pinned_shuffle, card.title))
            }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.cd_pinned_options, card.title))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    PinMenuItems(
                        pinned = true,
                        onPin = {},
                        onUnpin = onUnpin,
                        onAddToHome = onShortcut,
                        onDismiss = { menu = false },
                        canMoveUp = canMoveUp,
                        canMoveDown = canMoveDown,
                        onMoveUp = onMoveUp,
                        onMoveDown = onMoveDown,
                    )
                }
            }
        }
    }
}

@Composable
private fun PinCollage(albumIds: List<Long>, modifier: Modifier, description: String) {
    val covers = albumIds.take(4)
    val shape = RoundedCornerShape(LocalNavaShapes.current.small)
    val edge = LocalNavaTokens.current.home.rowMin
    when {
        covers.isEmpty() -> ArtworkPlaceholder(modifier.clip(shape), contentDescription = description)
        covers.size == 1 -> AlbumArt(
            albumId = covers[0],
            modifier = modifier,
            contentDescription = description,
            target = edge,
        )
        else -> Column(modifier.clip(shape)) {
            for (row in 0..1) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (column in 0..1) {
                        val album = covers.getOrNull(row * 2 + column)
                        val cell = Modifier.weight(1f).fillMaxHeight()
                        if (album == null) {
                            ArtworkPlaceholder(cell, corner = 0.dp)
                        } else {
                            AlbumArt(albumId = album, modifier = cell, corner = 0.dp, target = edge / 2)
                        }
                    }
                }
            }
        }
    }
}
