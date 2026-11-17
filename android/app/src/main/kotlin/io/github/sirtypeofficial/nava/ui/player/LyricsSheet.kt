// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Subject
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.settings.currentLineIndex
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import kotlinx.coroutines.delay

@Composable
internal fun LyricsSheet(
    player: NowPlayingUiState,
    lyrics: LyricsUiState,
    accent: Color?,
    reduced: Boolean,
    onSeek: (Long) -> Unit,
    onClose: () -> Unit,
) {
    val title = stringResource(R.string.lyrics_title)
    val closeLabel = stringResource(R.string.lyrics_close)
    val emptyTitle = stringResource(R.string.lyrics_empty_title)
    val emptyHint = stringResource(R.string.lyrics_empty_hint)
    val seekPrefix = stringResource(R.string.cd_lyrics_seek_line)
    val position = rememberLyricPosition(player)
    val activeIndex = if (lyrics.synced) currentLineIndex(lyrics.lines, position) else -1
    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex, lyrics.copyId, reduced, lyrics.synced) {
        if (!lyrics.synced || activeIndex !in lyrics.lines.indices) return@LaunchedEffect
        if (reduced) listState.scrollToItem(activeIndex) else listState.animateScrollToItem(activeIndex)
    }
    val scrim = if (accent == null) {
        Modifier
    } else {
        Modifier.background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.28f), Color.Transparent)))
    }
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .then(scrim)
                .padding(bottom = NavaSpacing.lg),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NavaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = NavaSpacing.sm),
                )
                IconButton(onClick = onClose, modifier = Modifier.size(NavaSpacing.touch)) {
                    Icon(Icons.Filled.Close, contentDescription = closeLabel)
                }
            }
            when {
                lyrics.phase == LyricsPhase.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                lyrics.phase != LyricsPhase.Ready || lyrics.lines.isEmpty() -> {
                    StatusMessage(
                        title = emptyTitle,
                        body = emptyHint,
                        icon = Icons.Filled.Subject,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 200.dp, max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(NavaSpacing.xs),
                    ) {
                        items(
                            count = lyrics.lines.size,
                            key = { index ->
                                val line = lyrics.lines[index]
                                "${line.timeMs ?: -1}-$index"
                            },
                            contentType = { "lyric" },
                        ) { index ->
                            val line = lyrics.lines[index]
                            val time = line.timeMs
                            val canSeek = lyrics.synced && time != null
                            val description = if (canSeek) "$seekPrefix, ${line.text}" else null
                            LyricRow(
                                text = line.text,
                                active = index == activeIndex,
                                accent = accent,
                                reduced = reduced,
                                description = description,
                                onClick = if (time == null) null else ({ onSeek(time) }),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricRow(
    text: String,
    active: Boolean,
    accent: Color?,
    reduced: Boolean,
    description: String?,
    onClick: (() -> Unit)?,
) {
    val highlight = (accent ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.18f)
    val background by animateColorAsState(
        targetValue = if (active) highlight else Color.Transparent,
        animationSpec = if (reduced) snap() else tween(durationMillis = 250),
        label = "lyricLine",
    )
    Text(
        text = text.ifBlank { "\u00a0" },
        style = MaterialTheme.typography.bodyLarge.copy(
            textDirection = TextDirection.Content,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .background(background)
            .clickable(enabled = onClick != null, onClick = { onClick?.invoke() })
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs)
            .semantics {
                selected = active
                description?.let { contentDescription = it }
            },
    )
}

@Composable
private fun rememberLyricPosition(state: NowPlayingUiState): Long {
    var now by remember(state.positionMs, state.sampledAtMs, state.isPlaying) {
        mutableLongStateOf(System.currentTimeMillis())
    }
    LaunchedEffect(state.isPlaying, state.positionMs, state.sampledAtMs) {
        if (!state.isPlaying) return@LaunchedEffect
        while (true) {
            now = System.currentTimeMillis()
            delay(250)
        }
    }
    return displayedPositionMs(state.positionMs, state.isPlaying, state.durationMs, state.sampledAtMs, now)
}
