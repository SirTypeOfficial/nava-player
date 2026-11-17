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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.ui.components.ReorderableLazyList
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.ui.library.creditLabel
import io.github.sirtypeofficial.nava.ui.playlist.LibrarySongMenu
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
            if (state.queue.isEmpty()) {
                StatusMessage(
                    title = stringResource(R.string.queue_empty_title),
                    body = stringResource(R.string.queue_empty_body),
                    icon = Icons.Filled.QueueMusic,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                ReorderableLazyList(
                    items = state.queue,
                    key = { it.entryId },
                    onMove = onMove,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp),
                ) { _, item, dragHandle ->
                    QueueRow(item, state.queue.lastIndex, dragHandle, onJump, onMove, onRemove, onPlayNext, onAddToQueue)
                }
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
        SwipeAway(onRemove = { onRemove(item.index) }, modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = NavaSpacing.touch)
                        .clickable { onJump(item.index) }
                        .semantics {
                            role = Role.Button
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
                LibrarySongMenu(
                    clusterKey = item.clusterKey,
                    copyId = CopyId(item.copyId),
                    source = item.source,
                    onPlayNext = { onPlayNext(item.index) },
                    onAddToQueue = { onAddToQueue(item.index) },
                    extra = { dismiss ->
                        DropdownMenuItem(
                            text = { Text(moveUp) },
                            enabled = item.index > 0,
                            onClick = {
                                dismiss()
                                onMove(item.index, item.index - 1)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(moveDown) },
                            enabled = item.index < lastIndex,
                            onClick = {
                                dismiss()
                                onMove(item.index, item.index + 1)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(remove) },
                            onClick = {
                                dismiss()
                                onRemove(item.index)
                            },
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun SwipeAway(
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val remove = rememberUpdatedState(onRemove)
    val once = remember { AtomicBoolean(false) }
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            val dismiss = value != SwipeToDismissBoxValue.Settled
            if (dismiss && once.compareAndSet(false, true)) remove.value()
            dismiss
        },
    )
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        backgroundContent = {
            val alignment = if (state.targetValue == SwipeToDismissBoxValue.EndToStart) {
                Alignment.CenterEnd
            } else {
                Alignment.CenterStart
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = NavaSpacing.lg),
                contentAlignment = alignment,
            ) {
                Text(
                    text = stringResource(R.string.queue_remove),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
        content = { content() },
    )
}
