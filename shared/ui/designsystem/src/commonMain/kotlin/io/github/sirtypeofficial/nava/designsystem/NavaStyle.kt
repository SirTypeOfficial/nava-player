// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Corner scale for [NavaShapes]. Compact, default, and rounded are the theme steps. */
object NavaCornerScale {
    const val MIN = 0.5f
    const val COMPACT = 0.5f
    const val DEFAULT = 1.0f
    const val ROUNDED = 1.5f
    const val MAX = 1.5f

    fun clamp(scale: Float): Float = scale.coerceIn(MIN, MAX)
}

/** The three corner choices in Settings. Each maps to one [NavaCornerScale] step. */
enum class CornerRadiusStep {
    Compact,
    Default,
    Rounded,
}

fun CornerRadiusStep.toScale(): Float = when (this) {
    CornerRadiusStep.Compact -> NavaCornerScale.COMPACT
    CornerRadiusStep.Default -> NavaCornerScale.DEFAULT
    CornerRadiusStep.Rounded -> NavaCornerScale.ROUNDED
}

fun cornerRadiusStepOf(scale: Float): CornerRadiusStep {
    val value = NavaCornerScale.clamp(scale)
    val compactEdge = (NavaCornerScale.COMPACT + NavaCornerScale.DEFAULT) / 2f
    val roundedEdge = (NavaCornerScale.DEFAULT + NavaCornerScale.ROUNDED) / 2f
    return when {
        value < compactEdge -> CornerRadiusStep.Compact
        value < roundedEdge -> CornerRadiusStep.Default
        else -> CornerRadiusStep.Rounded
    }
}

/** Glass strength. The shipped surface is [DEFAULT]. */
object NavaGlassIntensity {
    const val MIN = 0f
    const val DEFAULT = 0.6f
    const val MAX = 1f

    fun clamp(intensity: Float): Float = intensity.coerceIn(MIN, MAX)
}

/**
 * Small, medium, and large radii scale with [scale]. The pill stays fully round so the
 * navigation capsule and the Search button keep their shape at the default scale.
 */
data class NavaShapes(
    val scale: Float,
    val small: Dp,
    val medium: Dp,
    val large: Dp,
    val pill: Dp,
)

fun navaShapes(scale: Float = NavaCornerScale.DEFAULT): NavaShapes {
    val factor = NavaCornerScale.clamp(scale)
    return NavaShapes(
        scale = factor,
        small = 8.dp * factor,
        medium = 12.dp * factor,
        large = 16.dp * factor,
        pill = NavaTokens.Radius.pill,
    )
}

/**
 * Resolved glass. [scrimAlpha] is the translucent fill. The gradient stops are the
 * values the shell paints, and at [NavaGlassIntensity.DEFAULT] they match [NavaTokens.Glass].
 */
data class NavaGlass(
    val intensity: Float,
    val blur: Dp,
    val scrimAlpha: Float,
    val borderAlpha: Float,
    val gradientTopAlpha: Float,
    val gradientBottomAlpha: Float,
)

fun navaGlass(intensity: Float = NavaGlassIntensity.DEFAULT): NavaGlass {
    val value = NavaGlassIntensity.clamp(intensity)
    if (value == NavaGlassIntensity.DEFAULT) {
        return NavaGlass(
            intensity = value,
            blur = NavaTokens.Glass.blur,
            scrimAlpha = NavaTokens.Glass.surfaceAlpha,
            borderAlpha = NavaTokens.Glass.borderAlpha,
            gradientTopAlpha = NavaTokens.Glass.gradientTopAlpha,
            gradientBottomAlpha = NavaTokens.Glass.gradientBottomAlpha,
        )
    }
    val factor = value / NavaGlassIntensity.DEFAULT
    val scrim = (NavaTokens.Glass.surfaceAlpha * (2f - factor)).coerceIn(0f, 1f)
    return NavaGlass(
        intensity = value,
        blur = NavaTokens.Glass.blur * factor,
        scrimAlpha = scrim,
        borderAlpha = (NavaTokens.Glass.borderAlpha * factor).coerceIn(0f, 1f),
        gradientTopAlpha = (scrim + (NavaTokens.Glass.gradientTopAlpha - NavaTokens.Glass.surfaceAlpha))
            .coerceIn(0f, 1f),
        gradientBottomAlpha = (scrim - (NavaTokens.Glass.surfaceAlpha - NavaTokens.Glass.gradientBottomAlpha))
            .coerceIn(0f, 1f),
    )
}

/** API 31 is the first release with [android.graphics.RenderEffect]. Below that, use the scrim. */
const val GLASS_BLUR_MIN_SDK = 31

enum class GlassRender {
    Blur,
    Scrim,
}

fun glassRender(sdkInt: Int): GlassRender =
    if (sdkInt >= GLASS_BLUR_MIN_SDK) GlassRender.Blur else GlassRender.Scrim

/** Largest artwork backdrop blur, in dp. The settings slider is 0..1. */
const val ARTWORK_BLUR_MAX_DP = 48f

fun artworkBlurRadius(fraction: Float): Float =
    fraction.coerceIn(0f, 1f) * ARTWORK_BLUR_MAX_DP

/** Below API 31 the backdrop keeps the scrim and the blur radius is zero. */
fun artworkBackdropBlur(fraction: Float, sdkInt: Int): Float =
    if (glassRender(sdkInt) == GlassRender.Blur) artworkBlurRadius(fraction) else 0f

/**
 * What the shell should paint. Below API 31 the blur radius is zero and the scrim stays.
 */
data class GlassLayers(
    val render: GlassRender,
    val blur: Dp,
    val scrimAlpha: Float,
    val borderAlpha: Float,
    val gradientTopAlpha: Float,
    val gradientBottomAlpha: Float,
)

fun glassLayers(sdkInt: Int, glass: NavaGlass = navaGlass()): GlassLayers {
    val render = glassRender(sdkInt)
    return GlassLayers(
        render = render,
        blur = if (render == GlassRender.Blur) glass.blur else 0.dp,
        scrimAlpha = glass.scrimAlpha,
        borderAlpha = glass.borderAlpha,
        gradientTopAlpha = glass.gradientTopAlpha,
        gradientBottomAlpha = glass.gradientBottomAlpha,
    )
}

data class NavaMotion(
    val pressMs: Int = 200,
    val emphasizedMs: Int = 280,
    val mediumMs: Int = 300,
    val longMs: Int = 500,
    val emphasizedEasing: Easing = FastOutSlowInEasing,
    val reduceMotion: Boolean = false,
) {
    fun durationMs(baseMs: Int): Int = if (reduceMotion) 0 else baseMs
}

val LocalNavaShapes = staticCompositionLocalOf { navaShapes() }
val LocalNavaGlass = staticCompositionLocalOf { navaGlass() }
val LocalNavaMotion = staticCompositionLocalOf { NavaMotion() }
