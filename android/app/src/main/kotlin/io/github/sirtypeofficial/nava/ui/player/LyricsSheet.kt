// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.ui.components.AlbumArt
import io.github.sirtypeofficial.nava.ui.format.isolate
import io.github.sirtypeofficial.nava.settings.currentLineIndex
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

@Composable
internal fun LyricsSheet(
    player: NowPlayingUiState,
    lyrics: LyricsUiState,
    onColor: Color,
    reduced: Boolean,
    onSeek: (Long) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val title = stringResource(R.string.lyrics_title)
    val closeLabel = stringResource(R.string.lyrics_close)
    val emptyTitle = stringResource(R.string.lyrics_empty_title)
    val emptyHint = stringResource(R.string.lyrics_empty_hint)
    val seekPrefix = stringResource(R.string.cd_lyrics_seek_line)
    val credit = stringResource(R.string.lyrics_from_lrclib)
    val instrumentalLabel = stringResource(R.string.lyrics_instrumental)
    val position = rememberLyricPosition(player)
    val activeIndex = if (lyrics.synced) currentLineIndex(lyrics.lines, position) else -1
    val listState = rememberLazyListState()
    var pausedUntil by remember { mutableLongStateOf(0L) }
    var autoScrolling by remember { mutableStateOf(false) }
    val synced by rememberUpdatedState(lyrics.synced)
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect { moving ->
            if (moving && !autoScrolling && synced) {
                pausedUntil = lyricsPauseUntil(System.currentTimeMillis())
            }
        }
    }
    LaunchedEffect(activeIndex, lyrics.copyId, reduced, lyrics.synced, pausedUntil) {
        if (!lyrics.synced || activeIndex !in lyrics.lines.indices) return@LaunchedEffect
        val wait = pausedUntil - System.currentTimeMillis()
        if (wait > 0) delay(wait)
        if (!lyricsAutoFollow(System.currentTimeMillis(), pausedUntil)) return@LaunchedEffect
        val viewport = snapshotFlow { listState.layoutInfo.viewportSize.height }.first { it > 0 }
        val offset = lyricAnchorOffset(viewport)
        autoScrolling = true
        try {
            if (reduced) {
                listState.scrollToItem(activeIndex, offset)
            } else {
                listState.animateScrollToItem(activeIndex, offset)
            }
        } finally {
            autoScrolling = false
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(bottom = NavaSpacing.lg)
            .testTag("lyrics-sheet"),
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
                color = onColor,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = NavaSpacing.sm),
            )
            IconButton(onClick = onClose, modifier = Modifier.size(NavaSpacing.touch)) {
                Icon(Icons.Filled.Close, contentDescription = closeLabel, tint = onColor)
            }
        }
        LyricsTrackHeading(player, onColor)
        Spacer(Modifier.height(NavaSpacing.lg))
        when {
            lyrics.phase == LyricsPhase.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = onColor)
                }
            }
            lyrics.phase == LyricsPhase.Ready && lyrics.instrumental -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = instrumentalLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        color = onColor,
                        modifier = Modifier.semantics { contentDescription = instrumentalLabel },
                    )
                }
                if (lyrics.fromLrcLib) LyricsCredit(credit, onColor)
            }
            lyrics.phase != LyricsPhase.Ready || lyrics.lines.isEmpty() -> {
                StatusMessage(
                    title = emptyTitle,
                    body = emptyHint,
                    icon = Icons.Filled.Subject,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("lyrics-empty"),
                )
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(NavaSpacing.md),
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
                            active = lyrics.synced && index == activeIndex,
                            onColor = onColor,
                            reduced = reduced,
                            description = description,
                            onClick = if (time == null) {
                                null
                            } else {
                                {
                                    pausedUntil = 0L
                                    onSeek(time)
                                }
                            },
                        )
                    }
                }
                if (lyrics.fromLrcLib) LyricsCredit(credit, onColor)
            }
        }
    }
}

@Composable
private fun LyricsTrackHeading(player: NowPlayingUiState, onColor: Color) {
    val title = player.title.ifBlank { stringResource(R.string.unknown_title) }
    val artist = player.artist.ifBlank { stringResource(R.string.unknown_artist) }
    val hasArt = (player.mediaStoreAlbumId ?: 0L) != 0L || (player.mediaStoreId ?: 0L) != 0L
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NavaSpacing.lg)
            .heightIn(min = NavaSpacing.touch)
            .testTag("lyrics-heading"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
    ) {
        if (hasArt) {
            AlbumArt(
                albumId = player.mediaStoreAlbumId,
                mediaStoreId = player.mediaStoreId,
                modifier = Modifier.size(NavaSpacing.touch),
                contentDescription = stringResource(R.string.cd_artwork),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = isolate(title),
                style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Content),
                color = onColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("lyrics-track-title"),
            )
            Text(
                text = isolate(artist),
                style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                color = onColor.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LyricsCredit(credit: String, onColor: Color) {
    Text(
        text = credit,
        style = MaterialTheme.typography.bodySmall,
        color = onColor.copy(alpha = 0.7f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm)
            .semantics { contentDescription = credit },
    )
}

@Composable
private fun LyricRow(
    text: String,
    active: Boolean,
    onColor: Color,
    reduced: Boolean,
    description: String?,
    onClick: (() -> Unit)?,
) {
    val soften = if (!active && !reduced && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(1.5.dp)
    } else {
        Modifier
    }
    Text(
        text = text.ifBlank { "\u00a0" },
        style = if (active) {
            MaterialTheme.typography.headlineSmall.copy(
                textDirection = TextDirection.Content,
                fontWeight = FontWeight.Bold,
                color = onColor,
            )
        } else {
            MaterialTheme.typography.bodyLarge.copy(
                textDirection = TextDirection.Content,
                color = onColor.copy(alpha = 0.45f),
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .then(soften)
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
