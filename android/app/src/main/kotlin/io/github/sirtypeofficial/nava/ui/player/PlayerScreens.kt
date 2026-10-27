// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.player

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.player.RepeatMode
import io.github.sirtypeofficial.nava.ui.components.AlbumArt
import io.github.sirtypeofficial.nava.ui.format.formatClock
import io.github.sirtypeofficial.nava.ui.format.isolate
import kotlinx.coroutines.delay

@Composable
fun MiniPlayer(
    state: NowPlayingUiState,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
) {
    val playLabel = stringResource(R.string.action_play)
    val pauseLabel = stringResource(R.string.action_pause)
    val openLabel = stringResource(R.string.action_open_player)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = NavaSpacing.touch)
                .clickable(onClickLabel = openLabel, onClick = onOpen)
                .padding(horizontal = NavaSpacing.sm, vertical = NavaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NavaSpacing.sm),
        ) {
            AlbumArt(state.mediaStoreAlbumId, Modifier.size(NavaSpacing.touch))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = isolate(state.title.ifBlank { stringResource(R.string.unknown_title) }),
                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = isolate(state.artist.ifBlank { stringResource(R.string.unknown_artist) }),
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onToggle,
                modifier = Modifier.semantics {
                    stateDescription = if (state.isPlaying) pauseLabel else playLabel
                },
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) pauseLabel else playLabel,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    state: NowPlayingUiState,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: (Boolean) -> Unit,
    onRepeat: () -> Unit,
    onJump: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onRetry: () -> Unit,
    onFavorite: () -> Unit,
) {
    ArtworkColorTheme(albumId = state.mediaStoreAlbumId) {
        NowPlayingLayout(
            state = state,
            onBack = onBack,
            onToggle = onToggle,
            onPrevious = onPrevious,
            onNext = onNext,
            onSeek = onSeek,
            onShuffle = onShuffle,
            onRepeat = onRepeat,
            onJump = onJump,
            onMove = onMove,
            onRemove = onRemove,
            onRetry = onRetry,
            onFavorite = onFavorite,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NowPlayingLayout(
    state: NowPlayingUiState,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: (Boolean) -> Unit,
    onRepeat: () -> Unit,
    onJump: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onRetry: () -> Unit,
    onFavorite: () -> Unit,
) {
    var queueOpen by remember { mutableStateOf(false) }
    LaunchedEffect(state.hasTrack) {
        if (!state.hasTrack) queueOpen = false
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NavaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(NavaSpacing.md),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.action_close_player))
            }
            Spacer(modifier = Modifier.weight(1f))
            if (state.hasTrack) {
                IconButton(onClick = onFavorite, modifier = Modifier.size(NavaSpacing.touch)) {
                    Icon(
                        imageVector = if (state.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = stringResource(
                            if (state.favorite) R.string.action_unfavorite else R.string.action_favorite,
                        ),
                        tint = if (state.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        AlbumArt(state.mediaStoreAlbumId, Modifier.fillMaxWidth().heightIn(min = 240.dp))
        Text(
            text = isolate(state.title.ifBlank { stringResource(R.string.unknown_title) }),
            style = MaterialTheme.typography.headlineSmall.copy(textDirection = TextDirection.Content),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = isolate(state.artist.ifBlank { stringResource(R.string.unknown_artist) }),
            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (state.errorKey != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NavaSpacing.sm)) {
                Text(text = stringResource(errorMessage(state.errorKey)), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = NavaSpacing.touch)) {
                    Text(stringResource(R.string.action_retry))
                }
            }
        }
        SeekRow(state, onSeek)
        TransportRow(state, onPrevious, onToggle, onNext)
        RepeatRow(state, onShuffle, onRepeat)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { queueOpen = true }, modifier = Modifier.heightIn(min = NavaSpacing.touch)) {
                Icon(Icons.Filled.QueueMusic, contentDescription = null)
                Text(text = stringResource(R.string.action_queue), modifier = Modifier.padding(start = NavaSpacing.sm))
            }
        }
    }
    if (queueOpen) {
        ModalBottomSheet(onDismissRequest = { queueOpen = false }) {
            QueueSheet(state, onClose = { queueOpen = false }, onJump, onMove, onRemove)
        }
    }
}

@Composable
private fun SeekRow(state: NowPlayingUiState, onSeek: (Long) -> Unit) {
    val position = rememberPlaybackPosition(state)
    var drag by remember { mutableStateOf<Float?>(null) }
    val duration = state.durationMs.coerceAtLeast(0L)
    val rangeEnd = duration.coerceAtLeast(1L).toFloat()
    val value = (drag ?: position.toFloat()).coerceIn(0f, rangeEnd)
    Column {
        Slider(
            value = value,
            onValueChange = { drag = it },
            onValueChangeFinished = {
                drag?.let { onSeek(it.toLong()) }
                drag = null
            },
            valueRange = 0f..rangeEnd,
            enabled = duration > 0L,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = formatClock(value.toLong()), style = MaterialTheme.typography.labelSmall)
            Text(text = formatClock(duration), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun rememberPlaybackPosition(state: NowPlayingUiState): Long {
    var now by remember(state.positionMs, state.sampledAtMs, state.isPlaying) {
        mutableLongStateOf(state.sampledAtMs)
    }
    LaunchedEffect(state.isPlaying, state.positionMs, state.sampledAtMs) {
        if (!state.isPlaying) return@LaunchedEffect
        while (true) {
            now = System.currentTimeMillis()
            delay(500)
        }
    }
    return displayedPositionMs(state.positionMs, state.isPlaying, state.durationMs, state.sampledAtMs, now)
}

@Composable
private fun TransportRow(
    state: NowPlayingUiState,
    onPrevious: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
) {
    val playLabel = stringResource(R.string.action_play)
    val pauseLabel = stringResource(R.string.action_pause)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious, modifier = Modifier.size(NavaSpacing.touch)) {
            Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.action_previous))
        }
        IconButton(
            onClick = onToggle,
            modifier = Modifier
                .size(NavaSpacing.touch)
                .semantics { stateDescription = if (state.isPlaying) pauseLabel else playLabel },
        ) {
            Icon(
                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (state.isPlaying) pauseLabel else playLabel,
            )
        }
        IconButton(onClick = onNext, modifier = Modifier.size(NavaSpacing.touch)) {
            Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.action_next))
        }
    }
}

@Composable
private fun RepeatRow(
    state: NowPlayingUiState,
    onShuffle: (Boolean) -> Unit,
    onRepeat: () -> Unit,
) {
    val repeatLabel = stringResource(repeatText(state.repeat))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconToggleButton(checked = state.shuffle, onCheckedChange = onShuffle) {
            Icon(Icons.Filled.Shuffle, contentDescription = stringResource(R.string.action_shuffle))
        }
        IconButton(
            onClick = onRepeat,
            modifier = Modifier.semantics { selected = state.repeat != RepeatMode.Off },
        ) {
            Icon(
                imageVector = if (state.repeat == RepeatMode.One) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                contentDescription = repeatLabel,
            )
        }
    }
}

@Composable
private fun QueueSheet(
    state: NowPlayingUiState,
    onClose: () -> Unit,
    onJump: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    val current = state.queue.filter { it.current }
    val upcoming = state.queue.filter { !it.current }
    LazyColumn(modifier = Modifier.fillMaxWidth().padding(bottom = NavaSpacing.lg)) {
        item(contentType = "title") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = NavaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.queue_title),
                    modifier = Modifier.weight(1f).padding(start = NavaSpacing.sm),
                    style = MaterialTheme.typography.titleLarge,
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.queue_close))
                }
            }
        }
        if (current.isNotEmpty()) {
            item(contentType = "label") {
                Text(
                    text = stringResource(R.string.queue_now),
                    modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(current, key = { it.entryId }, contentType = { "queue" }) { item ->
                QueueRow(item, state.queue.lastIndex, onJump, onMove, onRemove)
            }
        }
        if (upcoming.isNotEmpty()) {
            item(contentType = "label") {
                Text(
                    text = stringResource(R.string.queue_next),
                    modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(upcoming, key = { it.entryId }, contentType = { "queue" }) { item ->
                QueueRow(item, state.queue.lastIndex, onJump, onMove, onRemove)
            }
        }
    }
}

@Composable
private fun QueueRow(
    item: QueueItemUi,
    lastIndex: Int,
    onJump: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().clickable { onJump(item.index) }.padding(horizontal = NavaSpacing.sm)) {
        Text(
            text = isolate(item.title.ifBlank { stringResource(R.string.unknown_title) }),
            style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (item.userQueued) {
            Text(
                text = stringResource(R.string.queue_next_up),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Row {
            TextButton(onClick = { onMove(item.index, item.index - 1) }, enabled = item.index > 0) {
                Text(stringResource(R.string.queue_move_up))
            }
            TextButton(onClick = { onMove(item.index, item.index + 1) }, enabled = item.index < lastIndex) {
                Text(stringResource(R.string.queue_move_down))
            }
            TextButton(onClick = { onRemove(item.index) }) {
                Text(stringResource(R.string.queue_remove))
            }
        }
    }
}

private fun repeatText(mode: RepeatMode): Int = when (mode) {
    RepeatMode.Off -> R.string.repeat_off
    RepeatMode.All -> R.string.repeat_all
    RepeatMode.One -> R.string.repeat_one
}

private fun errorMessage(key: String): Int = when (key) {
    "error_play_not" -> R.string.error_play_not
    "error_play_decoder" -> R.string.error_play_decoder
    "error_play_timeout" -> R.string.error_play_timeout
    else -> R.string.playback_error
}
