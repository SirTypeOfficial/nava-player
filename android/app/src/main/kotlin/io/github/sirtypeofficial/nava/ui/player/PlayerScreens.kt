// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.animation.ExperimentalSharedTransitionApi::class,
)

package io.github.sirtypeofficial.nava.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Subject
import androidx.compose.material3.Icon
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.LocalNavaMotion
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.designsystem.NavaTokens
import io.github.sirtypeofficial.nava.ui.components.GlassSurface
import io.github.sirtypeofficial.nava.ui.library.creditLabel
import io.github.sirtypeofficial.nava.designsystem.readableAccent
import io.github.sirtypeofficial.nava.designsystem.headerContrast
import io.github.sirtypeofficial.nava.player.RepeatMode
import io.github.sirtypeofficial.nava.ui.components.AlbumArt
import io.github.sirtypeofficial.nava.ui.components.ArtworkBackdrop
import io.github.sirtypeofficial.nava.ui.components.MotionEmphasizedMs
import io.github.sirtypeofficial.nava.ui.components.reducedMotion
import io.github.sirtypeofficial.nava.ui.format.formatClock
import io.github.sirtypeofficial.nava.ui.format.formatRemainingClock
import io.github.sirtypeofficial.nava.ui.format.isolate
import kotlin.math.abs
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MiniPlayer(
    state: NowPlayingUiState,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val playLabel = stringResource(R.string.action_play)
    val pauseLabel = stringResource(R.string.action_pause)
    val openLabel = stringResource(R.string.action_open_player)
    val previousLabel = stringResource(R.string.action_previous)
    val nextLabel = stringResource(R.string.action_next)
    val progressLabel = stringResource(R.string.cd_progress)
    val direction = LocalLayoutDirection.current
    val haptic = LocalHapticFeedback.current
    val motion = LocalNavaMotion.current
    val shapes = LocalNavaShapes.current
    val reduced = reducedMotion()
    val accentColor = rememberMiniPlayerAccent(state.mediaStoreAlbumId)
    val fillTarget = miniPlayerFill(
        MaterialTheme.colorScheme.surface,
        accentColor,
        MaterialTheme.colorScheme.onSurface,
    )
    val fill by animateColorAsState(
        targetValue = fillTarget,
        animationSpec = if (reduced) snap() else tween(motion.emphasizedMs, easing = motion.emphasizedEasing),
        label = "mini-tint",
    )
    val progressColor = readableAccent(
        accentColor ?: MaterialTheme.colorScheme.primary,
        fill,
        MaterialTheme.colorScheme.primary,
        minimum = 3.0,
    )
    val position = rememberPlaybackPosition(state)
    val fraction = if (state.durationMs <= 0L) 0f else (position.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    val toggle = hapticClick(onToggle)
    val offset = remember { Animatable(0f) }
    val rtl = direction == LayoutDirection.Rtl
    GlassSurface(
        color = fill,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = offset.value },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    role = Role.Button
                    testTag = "nava-mini-player"
                    testTagsAsResourceId = true
                    onClick(label = openLabel) {
                        onOpen()
                        true
                    }
                    customActions = listOf(
                        CustomAccessibilityAction(previousLabel) {
                            onPrevious()
                            true
                        },
                        CustomAccessibilityAction(nextLabel) {
                            onNext()
                            true
                        },
                    )
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NavaSpacing.touch),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = NavaSpacing.touch)
                    .pointerInput(direction, reduced) {
                        playerGestures(
                            threshold = 64.dp.toPx(),
                            limit = 96.dp.toPx(),
                            rtl = direction == LayoutDirection.Rtl,
                            onDrag = { offset.snapTo(it) },
                            onOpen = onOpen,
                            onSkip = { skip ->
                                if (skip == MiniSkip.Next) onNext() else onPrevious()
                            },
                            onTick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                            onSettle = {
                                if (reduced) {
                                    offset.snapTo(0f)
                                } else {
                                    offset.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                    )
                                }
                            },
                        )
                    }
                    .padding(horizontal = NavaSpacing.sm, vertical = NavaSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NavaSpacing.sm),
            ) {
                AlbumArt(
                    albumId = state.mediaStoreAlbumId,
                    modifier = Modifier
                        .size(NavaSpacing.touch)
                        .playerArtwork(sharedTransitionScope, animatedVisibilityScope, reduced),
                    contentDescription = stringResource(R.string.cd_artwork),
                    corner = shapes.medium,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = isolate(state.title.ifBlank { stringResource(R.string.unknown_title) }),
                        style = NavaTokens.Type.list.copy(textDirection = TextDirection.Content),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = isolate(
                            creditLabel(
                                state.artist,
                                stringResource(R.string.credits_unknown),
                                stringResource(R.string.unknown_artist),
                            ),
                        ),
                        style = NavaTokens.Type.listCompact.copy(textDirection = TextDirection.Content),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = toggle,
                modifier = Modifier
                    .size(NavaSpacing.touch)
                    .semantics { stateDescription = if (state.isPlaying) pauseLabel else playLabel },
            ) {
                PlayPauseIcon(playing = state.isPlaying, reduced = reduced, playLabel = playLabel, pauseLabel = pauseLabel)
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onNext()
                },
                modifier = Modifier.size(NavaSpacing.touch),
            ) {
                Icon(
                    Icons.Filled.SkipNext,
                    contentDescription = nextLabel,
                    modifier = Modifier.graphicsLayer { if (rtl) scaleX = -1f },
                )
            }
            }
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .semantics { contentDescription = progressLabel },
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
        }
    }
}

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
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
    sleepActions: SleepTimerActions,
    lyrics: LyricsUiState = LyricsUiState(),
    onShowLyrics: () -> Unit = {},
    onHideLyrics: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val reduced = reducedMotion()
    val blur = rememberArtworkBlur()
    ArtworkColorTheme(albumId = state.mediaStoreAlbumId) {
        val accent = LocalArtworkAccent.current
        val background = MaterialTheme.colorScheme.background
        val contrast = headerContrast(accent, background, MaterialTheme.colorScheme.onSurface)
        val spec: AnimationSpec<Color> =
            if (reduced) snap() else tween(MotionEmphasizedMs, easing = FastOutSlowInEasing)
        val top by animateColorAsState(targetValue = contrast.top, animationSpec = spec, label = "np-accent")
        val onTop by animateColorAsState(targetValue = contrast.onTop, animationSpec = spec, label = "np-on")
        val wash = if (accent == null) top else top.copy(alpha = 0.88f)
        Box(modifier = Modifier.fillMaxSize()) {
            ArtworkBackdrop(
                albumId = state.mediaStoreAlbumId,
                accent = accent,
                onTop = onTop,
                fraction = blur,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(wash, background))),
            ) {
                CompositionLocalProvider(LocalContentColor provides onTop) {
            NowPlayingLayout(
                state = state,
                reduced = reduced,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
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
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                sleepActions = sleepActions,
                lyrics = lyrics,
                onShowLyrics = onShowLyrics,
                onHideLyrics = onHideLyrics,
            )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingLayout(
    state: NowPlayingUiState,
    reduced: Boolean,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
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
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
    sleepActions: SleepTimerActions,
    lyrics: LyricsUiState,
    onShowLyrics: () -> Unit,
    onHideLyrics: () -> Unit,
) {
    var queueOpen by remember { mutableStateOf(false) }
    var sleepOpen by remember { mutableStateOf(false) }
    val accent = LocalArtworkAccent.current
    DisposableEffect(Unit) {
        onDispose { onHideLyrics() }
    }
    LaunchedEffect(state.hasTrack) {
        if (!state.hasTrack) {
            queueOpen = false
            sleepOpen = false
            onHideLyrics()
        }
    }
    val artworkScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.94f,
        animationSpec = if (reduced) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "artworkScale",
    )
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val art = minOf(maxWidth - NavaSpacing.lg * 2, maxHeight * 0.46f).coerceAtLeast(0.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = NavaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NavaSpacing.md),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(NavaSpacing.touch)) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.action_close_player))
                }
                Spacer(modifier = Modifier.weight(1f))
                if (state.hasTrack) {
                    TextButton(
                        onClick = onShowLyrics,
                        modifier = Modifier.heightIn(min = NavaSpacing.touch),
                    ) {
                        Icon(Icons.Filled.Subject, contentDescription = null)
                        Text(
                            text = stringResource(R.string.action_lyrics),
                            modifier = Modifier.padding(start = NavaSpacing.sm),
                        )
                    }
                    IconButton(onClick = hapticClick(onFavorite), modifier = Modifier.size(NavaSpacing.touch)) {
                        Icon(
                            imageVector = if (state.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = stringResource(
                                if (state.favorite) R.string.action_unfavorite else R.string.action_favorite,
                            ),
                            tint = if (state.favorite) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                        )
                    }
                }
            }
            AlbumArt(
                albumId = state.mediaStoreAlbumId,
                modifier = Modifier
                    .size(art)
                    .align(Alignment.CenterHorizontally)
                    .graphicsLayer {
                        scaleX = artworkScale
                        scaleY = artworkScale
                    }
                    .playerArtwork(sharedTransitionScope, animatedVisibilityScope, reduced),
                contentDescription = stringResource(R.string.cd_artwork),
            )
            Text(
                text = isolate(state.title.ifBlank { stringResource(R.string.unknown_title) }),
                style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Content),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = isolate(
                    creditLabel(
                        state.artist,
                        stringResource(R.string.credits_unknown),
                        stringResource(R.string.unknown_artist),
                    ),
                ),
                style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (state.errorKey != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NavaSpacing.sm),
                ) {
                    Text(text = stringResource(errorMessage(state.errorKey)), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = NavaSpacing.touch)) {
                        Text(stringResource(R.string.action_retry))
                    }
                }
            }
            SeekRow(state, onSeek)
            TransportRow(state, reduced, onPrevious, onToggle, onNext)
            RepeatRow(state, onShuffle, onRepeat)
            SleepTimerChip(state, onExtend = sleepActions.extend, onCancel = sleepActions.cancel)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { sleepOpen = true },
                    modifier = Modifier.heightIn(min = NavaSpacing.touch),
                ) {
                    Icon(Icons.Filled.Bedtime, contentDescription = null)
                    Text(
                        text = stringResource(R.string.action_sleep_timer),
                        modifier = Modifier.padding(start = NavaSpacing.sm),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = { queueOpen = true }, modifier = Modifier.heightIn(min = NavaSpacing.touch)) {
                    Icon(Icons.Filled.QueueMusic, contentDescription = null)
                    Text(text = stringResource(R.string.action_queue), modifier = Modifier.padding(start = NavaSpacing.sm))
                }
            }
        }
    }
    if (queueOpen) {
        QueueSheet(
            state = state,
            onClose = { queueOpen = false },
            onJump = onJump,
            onMove = onMove,
            onRemove = onRemove,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
        )
    }
    if (sleepOpen) {
        SleepTimerSheet(state = state, onClose = { sleepOpen = false }, actions = sleepActions)
    }
    if (lyrics.phase != LyricsPhase.Closed) {
        LyricsSheet(
            player = state,
            lyrics = lyrics,
            accent = accent,
            reduced = reduced,
            onSeek = onSeek,
            onClose = onHideLyrics,
        )
    }
}

@Composable
private fun SeekRow(state: NowPlayingUiState, onSeek: (Long) -> Unit) {
    val position = rememberPlaybackPosition(state)
    var drag by remember { mutableStateOf<Float?>(null) }
    val duration = state.durationMs.coerceAtLeast(0L)
    val rangeEnd = duration.coerceAtLeast(1L).toFloat()
    val value = (drag ?: position.toFloat()).coerceIn(0f, rangeEnd)
    val elapsedMs = value.toLong()
    val remainingMs = (duration - elapsedMs).coerceAtLeast(0L)
    val seekLabel = stringResource(R.string.cd_seek)
    val elapsedLabel = stringResource(R.string.cd_elapsed, formatClock(elapsedMs))
    val remainingLabel = stringResource(R.string.cd_remaining, formatClock(remainingMs))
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
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.semantics {
                contentDescription = seekLabel
                stateDescription = elapsedLabel
            },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = formatClock(elapsedMs),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = elapsedLabel
                },
            )
            Text(
                text = formatRemainingClock(remainingMs),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = remainingLabel
                },
            )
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
    reduced: Boolean,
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
        IconButton(onClick = hapticClick(onPrevious), modifier = Modifier.size(NavaSpacing.touch)) {
            Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.action_previous))
        }
        IconButton(
            onClick = hapticClick(onToggle),
            modifier = Modifier
                .size(NavaSpacing.touch)
                .semantics { stateDescription = if (state.isPlaying) pauseLabel else playLabel },
        ) {
            PlayPauseIcon(playing = state.isPlaying, reduced = reduced, playLabel = playLabel, pauseLabel = pauseLabel)
        }
        IconButton(onClick = hapticClick(onNext), modifier = Modifier.size(NavaSpacing.touch)) {
            Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.action_next))
        }
    }
}

@Composable
private fun PlayPauseIcon(playing: Boolean, reduced: Boolean, playLabel: String, pauseLabel: String) {
    AnimatedContent(
        targetState = playing,
        transitionSpec = {
            if (reduced) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                (fadeIn() + scaleIn(initialScale = 0.82f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.82f))
            }
        },
        label = "playPause",
    ) { isPlaying ->
        Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (isPlaying) pauseLabel else playLabel,
        )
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
        val shuffleState = stringResource(if (state.shuffle) R.string.state_on else R.string.state_off)
        IconToggleButton(
            checked = state.shuffle,
            onCheckedChange = onShuffle,
            modifier = Modifier
                .size(NavaSpacing.touch)
                .semantics { stateDescription = shuffleState },
        ) {
            Icon(Icons.Filled.Shuffle, contentDescription = stringResource(R.string.action_shuffle))
        }
        IconButton(
            onClick = onRepeat,
            modifier = Modifier
                .size(NavaSpacing.touch)
                .semantics { selected = state.repeat != RepeatMode.Off },
        ) {
            Icon(
                imageVector = if (state.repeat == RepeatMode.One) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                contentDescription = repeatLabel,
            )
        }
    }
}

@Composable
private fun hapticClick(action: () -> Unit): () -> Unit {
    val haptic = LocalHapticFeedback.current
    return {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        action()
    }
}

@Composable
private fun Modifier.playerArtwork(
    shared: SharedTransitionScope?,
    visibility: AnimatedVisibilityScope?,
    reduced: Boolean,
): Modifier {
    if (shared == null || visibility == null) return this
    return with(shared) {
        this@playerArtwork.sharedElement(
            rememberSharedContentState(key = "nava-player-artwork"),
            animatedVisibilityScope = visibility,
            boundsTransform = { _, _ -> if (reduced) snap<Rect>() else tween<Rect>(280) },
        )
    }
}

private suspend fun PointerInputScope.playerGestures(
    threshold: Float,
    limit: Float,
    rtl: Boolean,
    onDrag: suspend (Float) -> Unit,
    onOpen: () -> Unit,
    onSkip: (MiniSkip) -> Unit,
    onTick: () -> Unit,
    onSettle: suspend () -> Unit,
) {
    val slop = viewConfiguration.touchSlop
    coroutineScope {
    val gestureScope = this
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var totalX = 0f
        var totalY = 0f
        var pastSlop = false
        var ticked = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change == null) {
                gestureScope.launch { onSettle() }
                return@awaitEachGesture
            }
            val delta = change.position - change.previousPosition
            totalX += delta.x
            totalY += delta.y
            if (!pastSlop && (abs(totalX) > slop || abs(totalY) > slop)) pastSlop = true
            if (pastSlop && abs(totalX) > abs(totalY)) {
                change.consume()
                val dragTo = totalX.coerceIn(-limit, limit)
                gestureScope.launch { onDrag(dragTo) }
                if (!ticked && abs(totalX) >= threshold) {
                    ticked = true
                    onTick()
                }
            }
            if (!change.pressed) {
                if (change.previousPressed) {
                    val skip = if (pastSlop) miniPlayerSkip(totalX, totalY, threshold, rtl) else MiniSkip.None
                    when {
                        !pastSlop -> onOpen()
                        abs(totalY) > abs(totalX) && totalY <= -threshold -> onOpen()
                        skip != MiniSkip.None -> onSkip(skip)
                    }
                }
                gestureScope.launch { onSettle() }
                break
            }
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
    "shizuku_start_to_play" -> R.string.shizuku_start_to_play
    else -> R.string.playback_error
}
