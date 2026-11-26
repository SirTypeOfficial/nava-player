// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package io.github.sirtypeofficial.nava.ui.components

import android.content.ContentResolver
import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import io.github.sirtypeofficial.nava.designsystem.LocalNavaMotion

const val MotionPressMs = 150
const val MotionEmphasizedMs = 280

/**
 * True when the root theme already resolved Reduce motion.
 * Follow system with animator scale 0 is reduced. Off stays false even when the scale is 0.
 */
@Composable
fun reducedMotion(): Boolean = LocalNavaMotion.current.reduceMotion

fun animatorDurationScale(resolver: ContentResolver): Float =
    Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)

/**
 * Press scale, or Fluent opacity. The transform is a draw layer, so the list does not relayout.
 * Duration 0 (reduce-motion or intensity off) stays at rest.
 */
@Composable
fun Modifier.navaPress(interaction: MutableInteractionSource): Modifier {
    val motion = LocalNavaMotion.current
    val pressed by interaction.collectIsPressedAsState()
    val ms = motion.durationMs(motion.pressMs)
    val active = pressed && ms > 0
    val scale by animateFloatAsState(
        targetValue = if (active) motion.pressScale else 1f,
        animationSpec = if (ms == 0) snap() else tween(ms),
        label = "nava-press-scale",
    )
    val fade by animateFloatAsState(
        targetValue = if (active) motion.pressOpacity else 1f,
        animationSpec = if (ms == 0) snap() else tween(ms),
        label = "nava-press-alpha",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
        alpha = fade
    }
}

/** Insert, delete, and reorder of one lazy key. Library lists do not stagger. */
@Composable
fun LazyItemScope.navaItemPlacement(): Modifier {
    val motion = LocalNavaMotion.current
    val enter = motion.durationMs(motion.shortMs)
    val exit = motion.durationMs(motion.exitMs)
    val place = motion.durationMs(motion.mediumMs)
    return Modifier.animateItem(
        fadeInSpec = if (enter == 0) null else tween(enter),
        fadeOutSpec = if (exit == 0) null else tween(exit),
        placementSpec = if (place == 0) null else tween(place),
    )
}

@Composable
fun routeEnter(): EnterTransition {
    val motion = LocalNavaMotion.current
    val ms = motion.durationMs(motion.shortMs)
    if (ms == 0) return EnterTransition.None
    return fadeIn(tween(ms, easing = LinearOutSlowInEasing))
}

@Composable
fun routeExit(): ExitTransition {
    val motion = LocalNavaMotion.current
    val ms = motion.durationMs(motion.exitMs)
    if (ms == 0) return ExitTransition.None
    return fadeOut(tween(ms, easing = FastOutLinearInEasing))
}

@Composable
fun expandEnter(): EnterTransition {
    val motion = LocalNavaMotion.current
    val ms = motion.durationMs(motion.mediumMs)
    if (ms == 0) return EnterTransition.None
    return fadeIn(tween(ms, easing = FastOutSlowInEasing)) +
        slideInVertically(tween(ms, easing = FastOutSlowInEasing)) { full -> full / 8 }
}

@Composable
fun expandExit(): ExitTransition {
    val motion = LocalNavaMotion.current
    val ms = motion.durationMs(motion.exitMs)
    if (ms == 0) return ExitTransition.None
    return fadeOut(tween(ms, easing = FastOutLinearInEasing)) +
        slideOutVertically(tween(ms, easing = FastOutLinearInEasing)) { full -> full / 8 }
}
