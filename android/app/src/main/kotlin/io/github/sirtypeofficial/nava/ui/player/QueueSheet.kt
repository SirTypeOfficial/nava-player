// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.player.RepeatMode
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.ui.components.JumpToNowPlayingButton
import io.github.sirtypeofficial.nava.ui.components.ReorderableLazyList
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import io.github.sirtypeofficial.nava.ui.components.TrackFileFacts
import io.github.sirtypeofficial.nava.ui.components.TrackMenuButton
import io.github.sirtypeofficial.nava.ui.components.TrackRowKind
import io.github.sirtypeofficial.nava.ui.components.rememberTrackOpen
import io.github.sirtypeofficial.nava.ui.components.trackContextRequest
import io.github.sirtypeofficial.nava.ui.components.trackRowKind
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.library.creditLabel
import io.github.sirtypeofficial.nava.ui.playlist.LocalSongActions
import java.util.concurrent.atomic.AtomicBoolean

@Composable
internal fun QueueSheet(
    state: NowPlayingUiState,
    onClose: () -> Unit,
    onJump: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
    onShuffle: (Boolean) -> Unit,
    onRepeat: () -> Unit,
    onAutoplay: (Boolean) -> Unit,
    onStopAtEnd: (Boolean) -> Unit,
    onSave: () -> Unit,
    onClear: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = NavaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.queue_title),
                    modifier = Modifier.weight(1f).padding(start = NavaSpacing.sm),
                    style = MaterialTheme.typography.titleLarge,
                )
                IconButton(onClick = onClose, modifier = Modifier.size(NavaSpacing.touch)) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.queue_close))
                }
            }
            QueuePills(
                shuffle = state.shuffle,
                repeat = state.repeat,
                autoplay = state.autoplay,
                stopAtEnd = state.stopAtEnd,
                onShuffle = onShuffle,
                onRepeat = onRepeat,
                onAutoplay = onAutoplay,
                onStopAtEnd = onStopAtEnd,
            )
            if (state.queue.isEmpty()) {
                StatusMessage(
                    title = stringResource(R.string.queue_empty_title),
                    body = stringResource(R.string.queue_empty_body),
                    icon = Icons.Filled.QueueMusic,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                val listState = rememberLazyListState()
                Box(Modifier.fillMaxWidth().heightIn(max = 480.dp)) {
                ReorderableLazyList(
                    items = state.queue,
                    key = { it.entryId },
                    onMove = onMove,
                    modifier = Modifier.fillMaxWidth(),
                    listState = listState,
                ) { _, item, dragHandle ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        QueueSectionLead(state, item, onSave, onClear)
                        QueueRow(item, state.queue.lastIndex, dragHandle, onJump, onMove, onRemove, onPlayNext, onAddToQueue)
                    }
                }
                JumpToNowPlayingButton(
                    listState = listState,
                    targetIndex = state.currentIndex.takeIf { it in state.queue.indices },
                    itemCount = { state.queue.size },
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
                }
            }
            val contextName = state.contextLabel?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.queue_saved_name)
            val hasContextRow = state.queue.any { it.index > state.currentIndex && !it.userQueued }
            if (state.queue.isNotEmpty() && !hasContextRow) {
                ContinuingHeader(
                    name = contextName,
                    saveEnabled = state.queue.any { it.index > state.currentIndex },
                    clearEnabled = false,
                    onSave = onSave,
                    onClear = onClear,
                )
            }
        }
    }
}

@Composable
private fun QueueRow(
    item: QueueItemUi,
    lastIndex: Int,
    dragHandle: Modifier,
    onJump: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
) {
    val moveUp = stringResource(R.string.queue_move_up)
    val moveDown = stringResource(R.string.queue_move_down)
    val remove = stringResource(R.string.queue_remove)
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = NavaSpacing.touch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.DragIndicator,
            contentDescription = stringResource(R.string.action_reorder),
            modifier = dragHandle.size(NavaSpacing.touch).padding(NavaSpacing.md),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        QueueSwipeAway(
            rowKey = item.entryId,
            onRemove = { onRemove(item.index) },
            modifier = Modifier.weight(1f),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = NavaSpacing.touch)
                        .background(
                            if (item.current) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            } else {
                                Color.Transparent
                            },
                        )
                        .clickable { onJump(item.index) }
                        .semantics {
                            role = Role.Button
                            if (item.current) selected = true
                            customActions = listOf(
                                CustomAccessibilityAction(moveUp) {
                                    if (item.index <= 0) false else {
                                        onMove(item.index, item.index - 1)
                                        true
                                    }
                                },
                                CustomAccessibilityAction(moveDown) {
                                    if (item.index >= lastIndex) false else {
                                        onMove(item.index, item.index + 1)
                                        true
                                    }
                                },
                                CustomAccessibilityAction(remove) {
                                    onRemove(item.index)
                                    true
                                },
                            )
                        }
                        .padding(horizontal = NavaSpacing.sm, vertical = NavaSpacing.xs),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = isolate(item.title.ifBlank { stringResource(R.string.unknown_title) }),
                        style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.artist.isNotBlank()) {
                        Text(
                            text = isolate(
                                creditLabel(item.artist, stringResource(R.string.credits_unknown), item.artist),
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (item.current) {
                        Text(
                            text = stringResource(R.string.queue_now),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else if (item.userQueued) {
                        Text(
                            text = stringResource(R.string.queue_next_up),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                val actions = LocalSongActions.current
                val kind = item.sourceKind.trackRowKind()
                val openSong = rememberTrackOpen(
                    trackContextRequest(
                        title = item.title,
                        artist = item.artist,
                        copyId = item.copyId,
                        kind = kind,
                        favorite = actions?.isFavorite(item.clusterKey) == true,
                        onPlayNext = { onPlayNext(item.index) },
                        onAddToQueue = { onAddToQueue(item.index) },
                        mediaStoreAlbumId = item.mediaStoreAlbumId,
                        mediaStoreId = item.mediaStoreId,
                        documentUri = item.documentUri,
                        filePath = item.location.takeIf { kind != TrackRowKind.TelegramRemote && it.startsWith("/") },
                        hasAlbum = !item.albumLibraryId.isNullOrBlank(),
                        hasArtist = !item.artistLibraryId.isNullOrBlank(),
                        fromQueue = true,
                        canMoveUp = item.index > 0,
                        canMoveDown = item.index < lastIndex,
                        file = TrackFileFacts(
                            codec = item.codec,
                            bitrateBps = item.bitrateBps,
                            sizeBytes = item.sizeBytes,
                            location = item.location,
                            locationIsChat = kind == TrackRowKind.TelegramRemote,
                            source = item.sourceKind,
                        ),
                        albumLibraryId = item.albumLibraryId,
                        artistLibraryId = item.artistLibraryId,
                        folder = item.folder,
                        onAddToPlaylist = actions?.let { controller -> { controller.open(CopyId(item.copyId)) } },
                        onFavorite = actions?.let { controller -> { controller.toggle(item.clusterKey, item.source) } },
                        onRemove = { onRemove(item.index) },
                        onMoveUp = { onMove(item.index, item.index - 1) },
                        onMoveDown = { onMove(item.index, item.index + 1) },
                    ),
                )
                TrackMenuButton(openSong)
            }
        }
    }
}

@Composable
internal fun QueueSwipeAway(
    rowKey: Any,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val remove = rememberUpdatedState(onRemove)
    key(rowKey) {
        val once = remember { AtomicBoolean(false) }
        val state = rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                val dismiss = value != SwipeToDismissBoxValue.Settled
                if (dismiss && once.compareAndSet(false, true)) remove.value()
                dismiss
            },
        )
        val offset = try {
            state.requireOffset()
        } catch (_: IllegalStateException) {
            0f
        }
        val swiping = offset != 0f ||
            state.currentValue != SwipeToDismissBoxValue.Settled ||
            state.targetValue != SwipeToDismissBoxValue.Settled
        SwipeToDismissBox(
            state = state,
            modifier = modifier.clipToBounds(),
            backgroundContent = {
                if (swiping) {
                    val alignment = if (state.targetValue == SwipeToDismissBoxValue.StartToEnd) {
                        Alignment.CenterStart
                    } else {
                        Alignment.CenterEnd
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .padding(horizontal = NavaSpacing.lg)
                            .testTag("queue-remove-background"),
                        contentAlignment = alignment,
                    ) {
                        Text(
                            text = stringResource(R.string.queue_remove),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.testTag("queue-remove-label"),
                        )
                    }
                }
            },
            content = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    content()
                }
            },
        )
    }
}

@Composable
internal fun QueuePills(
    shuffle: Boolean,
    repeat: RepeatMode,
    autoplay: Boolean,
    stopAtEnd: Boolean,
    onShuffle: (Boolean) -> Unit,
    onRepeat: () -> Unit,
    onAutoplay: (Boolean) -> Unit,
    onStopAtEnd: (Boolean) -> Unit,
) {
    val on = stringResource(R.string.a11y_state_on)
    val off = stringResource(R.string.a11y_state_off)
    val repeatLabel = stringResource(repeatLabel(repeat))
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = NavaSpacing.sm, vertical = NavaSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(NavaSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(NavaSpacing.xs),
    ) {
        QueuePill(
            tag = "queue-pill-shuffle",
            label = stringResource(R.string.action_shuffle),
            state = if (shuffle) on else off,
            selected = shuffle,
            onClick = { onShuffle(!shuffle) },
        )
        QueuePill(
            tag = "queue-pill-repeat",
            label = repeatLabel,
            state = if (repeat == RepeatMode.Off) off else on,
            selected = repeat != RepeatMode.Off,
            onClick = onRepeat,
        )
        QueuePill(
            tag = "queue-pill-autoplay",
            label = stringResource(R.string.queue_autoplay),
            state = if (autoplay) on else off,
            selected = autoplay,
            onClick = { onAutoplay(!autoplay) },
        )
        QueuePill(
            tag = "queue-pill-stop",
            label = stringResource(R.string.queue_stop_at_end),
            state = if (stopAtEnd) on else off,
            selected = stopAtEnd,
            onClick = { onStopAtEnd(!stopAtEnd) },
        )
    }
}

@Composable
private fun QueuePill(
    tag: String,
    label: String,
    state: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        modifier = Modifier
            .testTag(tag)
            .heightIn(min = NavaSpacing.touch)
            .semantics {
                contentDescription = label
                stateDescription = state
            },
        shape = RoundedCornerShape(LocalNavaShapes.current.pill),
    )
}

@Composable
private fun QueueSectionLead(
    state: NowPlayingUiState,
    item: QueueItemUi,
    onSave: () -> Unit,
    onClear: () -> Unit,
) {
    if (item.current) {
        SectionTitle(stringResource(R.string.queue_now))
    }
    val firstUser = state.queue.firstOrNull { it.index > state.currentIndex && it.userQueued }
    if (item.entryId == firstUser?.entryId) {
        SectionTitle(stringResource(R.string.queue_next_in_queue))
    }
    val firstContext = state.queue.firstOrNull { it.index > state.currentIndex && !it.userQueued }
    if (item.entryId == firstContext?.entryId) {
        val name = state.contextLabel?.takeIf { it.isNotBlank() } ?: stringResource(R.string.queue_saved_name)
        ContinuingHeader(
            name = name,
            saveEnabled = state.queue.any { it.index > state.currentIndex },
            clearEnabled = true,
            onSave = onSave,
            onClear = onClear,
        )
    }
}

@Composable
private fun ContinuingHeader(
    name: String,
    saveEnabled: Boolean,
    clearEnabled: Boolean,
    onSave: () -> Unit,
    onClear: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = NavaSpacing.sm)) {
        SectionTitle(stringResource(R.string.queue_continuing_from, name))
        Row(horizontalArrangement = Arrangement.spacedBy(NavaSpacing.xs)) {
            TextButton(
                onClick = onSave,
                enabled = saveEnabled,
                modifier = Modifier.heightIn(min = NavaSpacing.touch),
            ) {
                Text(stringResource(R.string.queue_save))
            }
            TextButton(
                onClick = onClear,
                enabled = clearEnabled,
                modifier = Modifier.heightIn(min = NavaSpacing.touch),
            ) {
                Text(stringResource(R.string.queue_clear))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = NavaSpacing.sm, vertical = NavaSpacing.xs),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

private fun repeatLabel(mode: RepeatMode): Int = when (mode) {
    RepeatMode.Off -> R.string.action_repeat
    RepeatMode.All -> R.string.repeat_all
    RepeatMode.One -> R.string.repeat_one
}
