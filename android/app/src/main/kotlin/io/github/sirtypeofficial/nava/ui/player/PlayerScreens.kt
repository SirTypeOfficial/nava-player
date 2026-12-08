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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.activity.compose.BackHandler
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Subject
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.ui.library.goToFolderTarget
import io.github.sirtypeofficial.nava.designsystem.LocalNavaMotion
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.NavaShell
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.designsystem.NavaTokens
import io.github.sirtypeofficial.nava.ui.components.GlassSurface
import io.github.sirtypeofficial.nava.ui.library.creditLabel
import io.github.sirtypeofficial.nava.designsystem.readableAccent
import io.github.sirtypeofficial.nava.designsystem.headerContrast
import io.github.sirtypeofficial.nava.player.RepeatMode
import io.github.sirtypeofficial.nava.ui.components.AlbumArt
import io.github.sirtypeofficial.nava.ui.components.ArtworkBackdrop
import io.github.sirtypeofficial.nava.ui.components.reducedMotion
import io.github.sirtypeofficial.nava.ui.format.formatClock
import io.github.sirtypeofficial.nava.ui.settings.LabeledSlider
import io.github.sirtypeofficial.nava.ui.format.formatRemainingClock
import io.github.sirtypeofficial.nava.ui.format.isolate
import kotlin.math.abs
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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
    val tintMs = motion.durationMs(motion.mediumMs)
    val fill by animateColorAsState(
        targetValue = fillTarget,
        animationSpec = if (tintMs == 0) snap() else tween(tintMs, easing = motion.emphasizedEasing),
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
    val scope = rememberCoroutineScope()
    var rowWidth by remember { mutableIntStateOf(0) }
    var incoming by remember { mutableStateOf<MiniNeighbor?>(null) }
    val slideMs = motion.durationMs(motion.shortMs)
    val settleMs = motion.durationMs(motion.exitMs)
    val springSettle = motion.springActive()
    val trackId = rememberUpdatedState(state.copyId)
    val queueNow = rememberUpdatedState(state.queue)
    val indexNow = rememberUpdatedState(state.currentIndex)
    GlassSurface(
        color = fill,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaShell.miniPlayer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = NavaShell.miniPlayer)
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = NavaSpacing.touch)
                    .clipToBounds()
                    .onSizeChanged { rowWidth = it.width }
                    .pointerInput(direction, slideMs, settleMs, springSettle, motion.snapDamping, motion.snapStiffness) {
                        playerGestures(
                            threshold = miniCommitPx(size.width.toFloat()),
                            limit = size.width.toFloat(),
                            rtl = direction == LayoutDirection.Rtl,
                            onDrag = { total ->
                                val width = rowWidth.toFloat().coerceAtLeast(1f)
                                val skip = if (rtl == (total > 0f)) MiniSkip.Next else MiniSkip.Previous
                                val neighbor = miniNeighbor(queueNow.value, indexNow.value, skip)
                                val shown = miniShownDrag(total, width, neighbor != null)
                                offset.snapTo(shown)
                                incoming = if (shown == 0f) null else neighbor
                            },
                            onOpen = onOpen,
                            onSkip = { skip ->
                                scope.launch {
                                    val width = rowWidth.toFloat().coerceAtLeast(1f)
                                    val neighbor = miniNeighbor(queueNow.value, indexNow.value, skip)
                                    if (slideMs == 0 || neighbor == null) {
                                        if (skip == MiniSkip.Next) onNext() else onPrevious()
                                        offset.snapTo(0f)
                                        incoming = null
                                        return@launch
                                    }
                                    val before = trackId.value
                                    incoming = neighbor
                                    offset.animateTo(miniSlideOut(skip, width, rtl), tween(slideMs))
                                    if (skip == MiniSkip.Next) onNext() else onPrevious()
                                    val changed = withTimeoutOrNull(500) {
                                        snapshotFlow { trackId.value }.first { it != before }
                                    }
                                    if (changed != null) offset.snapTo(0f) else offset.animateTo(0f, tween(settleMs))
                                    incoming = null
                                }
                            },
                            onTick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                            onSettle = {
                                when {
                                    settleMs == 0 -> offset.snapTo(0f)
                                    springSettle -> offset.animateTo(
                                        0f,
                                        spring(dampingRatio = motion.snapDamping, stiffness = motion.snapStiffness),
                                    )
                                    else -> offset.animateTo(0f, tween(settleMs))
                                }
                                incoming = null
                            },
                        )
                    },
            ) {
                val slide = incoming
                if (slide != null) {
                    MiniTrackRow(
                        title = slide.title,
                        artist = slide.artist,
                        albumId = slide.albumId,
                        mediaStoreId = slide.mediaStoreId,
                        corner = shapes.small,
                        modifier = Modifier.fillMaxWidth().graphicsLayer {
                            translationX = offset.value + miniIncomingBase(offset.value, size.width, rtl)
                        },
                    )
                }
                MiniTrackRow(
                    title = state.title,
                    artist = state.artist,
                    albumId = state.mediaStoreAlbumId,
                    mediaStoreId = state.mediaStoreId,
                        corner = shapes.small,
                        contentDescription = stringResource(R.string.cd_artwork),
                    modifier = Modifier.fillMaxWidth().graphicsLayer { translationX = offset.value },
                    artworkModifier = Modifier.playerArtwork(sharedTransitionScope, animatedVisibilityScope, reduced),
                )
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
                    .height(NavaShell.progress)
                    .semantics { contentDescription = progressLabel },
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
        }
    }
}

private data class MiniNeighbor(
    val title: String,
    val artist: String,
    val albumId: Long?,
    val mediaStoreId: Long?,
)

private fun miniNeighbor(queue: List<QueueItemUi>, index: Int, skip: MiniSkip): MiniNeighbor? {
    val item = when (skip) {
        MiniSkip.Next -> queue.getOrNull(index + 1)
        MiniSkip.Previous -> queue.getOrNull(index - 1)
        MiniSkip.None -> null
    } ?: return null
    return MiniNeighbor(item.title, item.artist, item.mediaStoreAlbumId, item.mediaStoreId)
}

@Composable
private fun MiniTrackRow(
    title: String,
    artist: String,
    albumId: Long?,
    mediaStoreId: Long?,
    corner: Dp,
    modifier: Modifier = Modifier,
    artworkModifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Row(
        modifier = modifier
            .heightIn(min = NavaSpacing.touch)
            .padding(horizontal = NavaSpacing.sm, vertical = NavaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NavaSpacing.sm),
    ) {
        AlbumArt(
            albumId = albumId,
            mediaStoreId = mediaStoreId,
            modifier = artworkModifier.size(NavaSpacing.touch),
            contentDescription = contentDescription,
            corner = corner,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = isolate(title.ifBlank { stringResource(R.string.unknown_title) }),
                style = NavaTokens.Type.list.copy(textDirection = TextDirection.Content),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = isolate(
                    creditLabel(
                        artist,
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
    onOpenAlbum: (String) -> Unit = {},
    onOpenArtist: (String) -> Unit = {},
    onGoToFolder: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onShare: () -> Unit = {},
    onAudioOutput: () -> Unit = {},
    onSpeed: (Float) -> Unit = {},
    onPitch: (Float) -> Unit = {},
    onAutoplay: (Boolean) -> Unit = {},
    onStopAtEnd: (Boolean) -> Unit = {},
    onSaveQueue: () -> Unit = {},
    onClearQueue: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    // System back, including a completed predictive-back gesture, dismisses the sheet.
    BackHandler(onBack = onBack)
    val reduced = reducedMotion()
    val blur = rememberArtworkBlur()
    ArtworkColorTheme(albumId = state.mediaStoreAlbumId) {
        val accent = LocalArtworkAccent.current
        val background = MaterialTheme.colorScheme.background
        val contrast = headerContrast(accent, background, MaterialTheme.colorScheme.onSurface)
        val motion = LocalNavaMotion.current
        val spec: AnimationSpec<Color> =
            if (reduced) snap() else tween(motion.durationMs(motion.mediumMs), easing = motion.emphasizedEasing)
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
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onGoToFolder = onGoToFolder,
                onAddToPlaylist = onAddToPlaylist,
                onShare = onShare,
                onAudioOutput = onAudioOutput,
                onSpeed = onSpeed,
                onPitch = onPitch,
                onAutoplay = onAutoplay,
                onStopAtEnd = onStopAtEnd,
                onSaveQueue = onSaveQueue,
                onClearQueue = onClearQueue,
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
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onGoToFolder: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
    onAudioOutput: () -> Unit,
    onSpeed: (Float) -> Unit,
    onPitch: (Float) -> Unit,
    onAutoplay: (Boolean) -> Unit,
    onStopAtEnd: (Boolean) -> Unit,
    onSaveQueue: () -> Unit,
    onClearQueue: () -> Unit,
) {
    var queueOpen by remember { mutableStateOf(false) }
    var sleepOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var speedOpen by remember { mutableStateOf(false) }
    val onColor = LocalContentColor.current
    val shapes = LocalNavaShapes.current
    val direction = LocalLayoutDirection.current
    val haptic = LocalHapticFeedback.current
    val rtl = direction == LayoutDirection.Rtl
    val shareable = canShareLocalFile(state.source, state.mediaStoreId, state.documentUri)
    val closeLabel = stringResource(R.string.action_close_player)
    val handleLabel = stringResource(R.string.cd_player_handle)
    val previousLabel = stringResource(R.string.action_previous)
    val nextLabel = stringResource(R.string.action_next)
    val artistLabel = stringResource(R.string.action_go_to_artist)
    DisposableEffect(Unit) {
        onDispose { onHideLyrics() }
    }
    LaunchedEffect(state.hasTrack) {
        if (!state.hasTrack) {
            queueOpen = false
            sleepOpen = false
            menuOpen = false
            speedOpen = false
            onHideLyrics()
        }
    }
    val artworkScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.94f,
        animationSpec = if (reduced) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "artworkScale",
    )
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .semantics { testTag = "now-playing-sheet" },
    ) {
        val art = minOf(maxWidth - NavaSpacing.lg * 2, maxHeight * 0.42f).coerceAtLeast(0.dp)
        if (lyrics.phase == LyricsPhase.Closed) {
        val density = LocalDensity.current
        val pullToCollapse = remember(onBack, density) {
            with(density) { PullDownToCollapse(96.dp.toPx(), 1200.dp.toPx(), onBack, onOpenQueue = { queueOpen = true }) }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(pullToCollapse)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = NavaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NavaSpacing.md),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = NavaSpacing.touch, height = NavaSpacing.touch)
                        .semantics {
                            testTag = "now-playing-handle"
                            contentDescription = handleLabel
                            customActions = listOf(
                                CustomAccessibilityAction(closeLabel) {
                                    onBack()
                                    true
                                },
                            )
                        }
                        .pointerInput(onBack) {
                            dismissHandle(72.dp.toPx(), viewConfiguration.touchSlop, onBack)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(onColor.copy(alpha = 0.7f)),
                    )
                }
                if (state.hasTrack) {
                    Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.size(NavaSpacing.touch),
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_player_menu))
                        }
                        PlayerOverflowMenu(
                            expanded = menuOpen,
                            state = state,
                            shareable = shareable,
                            onDismiss = { menuOpen = false },
                            onSleep = { sleepOpen = true },
                            onOpenAlbum = onOpenAlbum,
                            onOpenArtist = onOpenArtist,
                            onGoToFolder = onGoToFolder,
                            onAddToPlaylist = onAddToPlaylist,
                            onShare = onShare,
                            onSpeed = { speedOpen = true },
                        )
                    }
                }
            }
            AlbumArt(
                albumId = state.mediaStoreAlbumId,
                mediaStoreId = state.mediaStoreId,
                corner = shapes.large,
                target = art,
                modifier = Modifier
                    .size(art)
                    .align(Alignment.CenterHorizontally)
                    .graphicsLayer {
                        scaleX = artworkScale
                        scaleY = artworkScale
                    }
                    .playerArtwork(sharedTransitionScope, animatedVisibilityScope, reduced)
                    .pointerInput(rtl, onNext, onPrevious) {
                        artworkSwipeGesture(64.dp.toPx(), rtl) { skip ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (skip == MiniSkip.Next) onNext() else onPrevious()
                        }
                    }
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction(nextLabel) {
                                onNext()
                                true
                            },
                            CustomAccessibilityAction(previousLabel) {
                                onPrevious()
                                true
                            },
                        )
                    },
                contentDescription = stringResource(R.string.cd_artwork),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = isolate(state.title.ifBlank { stringResource(R.string.unknown_title) }),
                    style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Content),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (state.hasTrack) {
                    IconButton(onClick = hapticClick(onFavorite), modifier = Modifier.size(NavaSpacing.touch)) {
                        Icon(
                            imageVector = if (state.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = stringResource(
                                if (state.favorite) R.string.action_unfavorite else R.string.action_favorite,
                            ),
                            tint = if (state.favorite) MaterialTheme.colorScheme.primary else onColor,
                        )
                    }
                }
            }
            Text(
                text = isolate(
                    creditLabel(
                        state.artist,
                        stringResource(R.string.credits_unknown),
                        stringResource(R.string.unknown_artist),
                    ),
                ),
                style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NavaSpacing.touch)
                    .clickable(enabled = state.artistLibraryId != null) {
                        state.artistLibraryId?.let(onOpenArtist)
                    }
                    .semantics {
                        val artistId = state.artistLibraryId
                        if (artistId != null) {
                            role = Role.Button
                            customActions = listOf(
                                CustomAccessibilityAction(artistLabel) {
                                    onOpenArtist(artistId)
                                    true
                                },
                            )
                        }
                    },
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
            TransportRow(state, reduced, onPrevious, onToggle, onNext, onShuffle, onRepeat)
            SleepTimerChip(state, onExtend = sleepActions.extend, onCancel = sleepActions.cancel)
            SheetActionRow(
                onLyrics = onShowLyrics,
                onOutput = onAudioOutput,
                onQueue = { queueOpen = true },
            )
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
            onShuffle = onShuffle,
            onRepeat = onRepeat,
            onAutoplay = onAutoplay,
            onStopAtEnd = onStopAtEnd,
            onSave = onSaveQueue,
            onClear = onClearQueue,
        )
    }
    if (sleepOpen) {
        SleepTimerSheet(state = state, onClose = { sleepOpen = false }, actions = sleepActions)
    }
    if (speedOpen) {
        SpeedPitchSheet(
            speed = state.speed,
            pitch = state.pitch,
            onSpeed = onSpeed,
            onPitch = onPitch,
            onClose = { speedOpen = false },
        )
    }
        } else {
            LyricsSheet(
                player = state,
                lyrics = lyrics,
                onColor = onColor,
                reduced = reduced,
                onSeek = onSeek,
                onClose = onHideLyrics,
            )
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
    onShuffle: (Boolean) -> Unit,
    onRepeat: () -> Unit,
) {
    val playLabel = stringResource(R.string.action_play)
    val pauseLabel = stringResource(R.string.action_pause)
    val repeatLabel = stringResource(repeatText(state.repeat))
    val shuffleState = stringResource(if (state.shuffle) R.string.a11y_state_on else R.string.a11y_state_off)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconToggleButton(
            checked = state.shuffle,
            onCheckedChange = onShuffle,
            modifier = Modifier
                .size(NavaSpacing.touch)
                .semantics { stateDescription = shuffleState },
        ) {
            Icon(Icons.Filled.Shuffle, contentDescription = stringResource(R.string.action_shuffle))
        }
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
private fun SheetActionRow(
    onLyrics: () -> Unit,
    onOutput: () -> Unit,
    onQueue: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SheetAction(Icons.Filled.Subject, R.string.action_lyrics, "now-playing-lyrics", Modifier.weight(1f), onLyrics)
        SheetAction(Icons.Filled.VolumeUp, R.string.action_audio_output, "now-playing-output", Modifier.weight(1f), onOutput)
        SheetAction(Icons.Filled.QueueMusic, R.string.action_queue, "now-playing-queue", Modifier.weight(1f), onQueue)
    }
}

@Composable
private fun SheetAction(
    icon: ImageVector,
    label: Int,
    tag: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val text = stringResource(label)
    Column(
        modifier = modifier
            .heightIn(min = NavaSpacing.touch)
            .semantics {
                testTag = tag
                role = Role.Button
                contentDescription = text
            }
            .clickable(onClick = onClick)
            .padding(vertical = NavaSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null)
        Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlayPauseIcon(playing: Boolean, reduced: Boolean, playLabel: String, pauseLabel: String) {
    val motion = LocalNavaMotion.current
    val enterMs = motion.durationMs(motion.shortMs)
    val exitMs = motion.durationMs(motion.exitMs)
    AnimatedContent(
        targetState = playing,
        transitionSpec = {
            if (reduced || enterMs == 0) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn(tween(enterMs)) togetherWith fadeOut(tween(exitMs))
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
    val ms = LocalNavaMotion.current.durationMs(LocalNavaMotion.current.mediumMs)
    return with(shared) {
        this@playerArtwork.sharedElement(
            rememberSharedContentState(key = "nava-player-artwork"),
            animatedVisibilityScope = visibility,
            boundsTransform = { _, _ -> if (reduced || ms == 0) snap<Rect>() else tween<Rect>(ms) },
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
                    val shouldSkip = skip != MiniSkip.None
                    when {
                        !pastSlop -> onOpen()
                        abs(totalY) > abs(totalX) && totalY <= -threshold -> onOpen()
                        shouldSkip -> onSkip(skip)
                    }
                    if (shouldSkip) return@awaitEachGesture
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

@Composable
private fun PlayerOverflowMenu(
    expanded: Boolean,
    state: NowPlayingUiState,
    shareable: Boolean,
    onDismiss: () -> Unit,
    onSleep: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onGoToFolder: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
    onSpeed: () -> Unit,
) {
    val canFolder = goToFolderTarget(
        state.copyId.orEmpty(),
        remoteOnly = state.source == SourceKind.Telegram,
        folder = state.folder,
    ) != null
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        for (action in playerMenuActions(shareable, canFolder)) {
            when (action) {
                PlayerMenuAction.SleepTimer -> MenuRow(R.string.action_sleep_timer, onDismiss, onSleep)
                PlayerMenuAction.GoToAlbum -> MenuRow(
                    label = R.string.action_go_to_album,
                    enabled = state.albumLibraryId != null,
                    onDismiss = onDismiss,
                    onClick = { state.albumLibraryId?.let(onOpenAlbum) },
                )
                PlayerMenuAction.GoToArtist -> MenuRow(
                    label = R.string.action_go_to_artist,
                    enabled = state.artistLibraryId != null,
                    onDismiss = onDismiss,
                    onClick = { state.artistLibraryId?.let(onOpenArtist) },
                )
                PlayerMenuAction.GoToFolder -> MenuRow(R.string.action_go_to_folder, onDismiss, onGoToFolder)
                PlayerMenuAction.AddToPlaylist -> MenuRow(R.string.action_add_to_playlist, onDismiss, onAddToPlaylist)
                PlayerMenuAction.Share -> MenuRow(R.string.action_share, onDismiss, onShare)
                PlayerMenuAction.SpeedPitch -> MenuRow(R.string.action_speed_pitch, onDismiss, onSpeed)
            }
        }
    }
}

@Composable
private fun MenuRow(
    label: Int,
    onDismiss: () -> Unit,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        enabled = enabled,
        onClick = {
            onDismiss()
            onClick()
        },
        modifier = Modifier.heightIn(min = NavaSpacing.touch),
    )
}

@Composable
private fun SpeedPitchSheet(
    speed: Float,
    pitch: Float,
    onSpeed: (Float) -> Unit,
    onPitch: (Float) -> Unit,
    onClose: () -> Unit,
) {
    val speedCd = stringResource(R.string.settings_speed_cd, speed)
    val pitchCd = stringResource(R.string.settings_pitch_cd, pitch)
    ModalBottomSheet(onDismissRequest = onClose) {
        Text(
            text = stringResource(R.string.action_speed_pitch),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        )
        LabeledSlider(
            title = stringResource(R.string.settings_speed),
            value = speed,
            range = 0.5f..2f,
            steps = 29,
            description = speedCd,
            onChange = onSpeed,
        )
        LabeledSlider(
            title = stringResource(R.string.settings_pitch),
            value = pitch,
            range = 0.5f..2f,
            steps = 29,
            description = pitchCd,
            onChange = onPitch,
        )
        Spacer(modifier = Modifier.height(NavaSpacing.lg))
    }
}

private suspend fun PointerInputScope.dismissHandle(
    threshold: Float,
    slop: Float,
    onDismiss: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown()
        var totalX = 0f
        var totalY = 0f
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            val delta = change.position - change.previousPosition
            totalX += delta.x
            totalY += delta.y
            if (abs(totalY) > abs(totalX) && abs(totalY) > slop) change.consume()
            if (!change.pressed) {
                val tap = abs(totalX) < slop && abs(totalY) < slop
                if (tap || dismissSheetByDrag(totalX, totalY, threshold)) onDismiss()
                break
            }
        }
    }
}

private suspend fun PointerInputScope.artworkSwipeGesture(
    threshold: Float,
    rtl: Boolean,
    onSkip: (MiniSkip) -> Unit,
) {
    val slop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var totalX = 0f
        var totalY = 0f
        var past = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            val delta = change.position - change.previousPosition
            totalX += delta.x
            totalY += delta.y
            if (!past && (abs(totalX) > slop || abs(totalY) > slop)) past = true
            if (past && abs(totalX) > abs(totalY)) change.consume()
            if (!change.pressed) {
                val skip = artworkSkip(totalX, totalY, threshold, rtl)
                if (skip != MiniSkip.None) onSkip(skip)
                break
            }
        }
    }
}
