// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.settings.RowSwipeAction
import io.github.sirtypeofficial.nava.settings.RowSwipeSettings
import io.github.sirtypeofficial.nava.settings.SWIPE_FRACTION
import io.github.sirtypeofficial.nava.settings.clampedSwipeOffset
import io.github.sirtypeofficial.nava.settings.swipeActionForOffset
import io.github.sirtypeofficial.nava.settings.swipeThresholdCrossed
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

data class SongSwipeTarget(
    val copyId: String,
    val clusterKey: String,
    val favoriteSource: FavoriteSource,
    val mediaStoreId: Long?,
    val label: String,
    val reorderMode: Boolean = false,
    val inQueue: Boolean = false,
)

class SongSwipeController(
    val settings: RowSwipeSettings,
    private val onPerform: (SongSwipeTarget, RowSwipeAction) -> Unit,
) {
    fun perform(target: SongSwipeTarget, action: RowSwipeAction) {
        if (action == RowSwipeAction.None) return
        onPerform(target, action)
    }
}

val LocalSongSwipe = staticCompositionLocalOf<SongSwipeController?> { null }

fun LibraryRow.toSongSwipe(reorderMode: Boolean = false): SongSwipeTarget = SongSwipeTarget(
    copyId = copy.id.value,
    clusterKey = copy.clusterId?.value ?: copy.id.value,
    favoriteSource = if (copy.source == SourceKind.Telegram) FavoriteSource.Telegram else FavoriteSource.Local,
    mediaStoreId = mediaStoreId,
    label = copy.title,
    reorderMode = reorderMode,
)

@Composable
internal fun swipeActionLabel(action: RowSwipeAction): String = stringResource(
    when (action) {
        RowSwipeAction.None -> R.string.settings_swipe_none
        RowSwipeAction.Like -> R.string.settings_swipe_like
        RowSwipeAction.AddToQueue -> R.string.settings_swipe_queue
        RowSwipeAction.PlayNext -> R.string.settings_swipe_next
        RowSwipeAction.Hide -> R.string.settings_swipe_hide
    },
)

@Composable
fun SongSwipeBox(
    settings: RowSwipeSettings,
    onAction: (RowSwipeAction) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reduced = reducedMotion()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var offsetPx by remember { mutableFloatStateOf(0f) }
    var widthPx by remember { mutableFloatStateOf(1f) }
    var lastAbs by remember { mutableFloatStateOf(0f) }
    val revealed = swipeActionForOffset(offsetPx, widthPx, rtl, settings, thresholdFraction = 0f)
        ?: if (offsetPx >= 0f) settings.towardEnd else settings.towardStart
    Box(
        modifier
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(settings, rtl, reduced) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var totalX = 0f
                    var totalY = 0f
                    var dragging = false
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (dragging) {
                                val action = swipeActionForOffset(offsetPx, widthPx, rtl, settings)
                                val start = offsetPx
                                scope.launch {
                                    Animatable(start).animateTo(0f, tween(if (reduced) 0 else 280)) {
                                        offsetPx = value
                                    }
                                }
                                lastAbs = 0f
                                if (action != null) onAction(action)
                            }
                            break
                        }
                        val delta = change.positionChange()
                        totalX += delta.x
                        totalY += delta.y
                        val slop = viewConfiguration.touchSlop
                        if (!dragging && abs(totalX) > slop && abs(totalX) > abs(totalY)) {
                            dragging = true
                        }
                        if (dragging) {
                            change.consume()
                            val next = clampedSwipeOffset(offsetPx + delta.x, rtl, settings)
                            offsetPx = next
                            val fraction = abs(next) / widthPx
                            if (swipeThresholdCrossed(lastAbs, fraction, SWIPE_FRACTION)) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            lastAbs = fraction
                        }
                    }
                }
            },
    ) {
        if (revealed != RowSwipeAction.None && offsetPx != 0f) {
            val colors = swipeRevealColors(revealed)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.first)
                    .padding(horizontal = NavaSpacing.lg),
                contentAlignment = if (offsetPx > 0f) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = swipeIcon(revealed),
                    contentDescription = swipeActionLabel(revealed),
                    tint = colors.second,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Box(Modifier.offset { IntOffset(offsetPx.roundToInt(), 0) }) {
            content()
        }
    }
}

@Composable
private fun swipeRevealColors(action: RowSwipeAction): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (action) {
        RowSwipeAction.Like -> scheme.error to scheme.onError
        RowSwipeAction.AddToQueue -> scheme.primary to scheme.onPrimary
        RowSwipeAction.PlayNext -> scheme.primaryContainer to scheme.onPrimaryContainer
        RowSwipeAction.Hide -> scheme.secondaryContainer to scheme.onSecondaryContainer
        RowSwipeAction.None -> scheme.surface to scheme.onSurface
    }
}

private fun swipeIcon(action: RowSwipeAction): ImageVector = when (action) {
    RowSwipeAction.Like -> Icons.Filled.Favorite
    RowSwipeAction.AddToQueue -> Icons.Filled.PlaylistAdd
    RowSwipeAction.PlayNext -> Icons.Filled.SkipNext
    RowSwipeAction.Hide -> Icons.Filled.VisibilityOff
    RowSwipeAction.None -> Icons.Filled.Favorite
}
