// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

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

/** Glass strength. Immersive Audio defaults to none. [RECIPE] is the frosted look at 0.6. */
object NavaGlassIntensity {
    const val MIN = 0f
    const val DEFAULT = 0f
    const val RECIPE = 0.6f
    const val MAX = 1f

    fun clamp(intensity: Float): Float = if (intensity.isFinite()) intensity.coerceIn(MIN, MAX) else DEFAULT
}

/**
 * Small, medium, and large radii scale with [scale]. [pill] and [full] stay round.
 * [small], [medium], and [large] are the code names for sm, md, and lg.
 */
data class NavaShapes(
    val scale: Float,
    val xs: Dp,
    val small: Dp,
    val medium: Dp,
    val large: Dp,
    val xl: Dp,
    val pill: Dp,
    val full: Dp,
)

private data class RadiusBase(val xs: Float, val sm: Float, val md: Float, val lg: Float, val xl: Float)

private fun NavaDesignStyle.radiusBase(): RadiusBase = when (this) {
    NavaDesignStyle.ImmersiveAudio, NavaDesignStyle.Aurora -> RadiusBase(4f, 8f, 12f, 16f, 24f)
    NavaDesignStyle.Material3 -> RadiusBase(4f, 8f, 12f, 16f, 16f)
    NavaDesignStyle.Fluent2 -> RadiusBase(4f, 4f, 4f, 8f, 8f)
    NavaDesignStyle.Cupertino -> RadiusBase(8f, 8f, 12f, 16f, 24f)
    NavaDesignStyle.LiquidGlass -> RadiusBase(8f, 8f, 12f, 20f, 24f)
    NavaDesignStyle.DarkMinimal -> RadiusBase(0f, 0f, 0f, 0f, 0f)
    NavaDesignStyle.Bento -> RadiusBase(8f, 8f, 16f, 24f, 24f)
    NavaDesignStyle.Retro -> RadiusBase(4f, 4f, 4f, 4f, 4f)
}

fun navaShapes(
    scale: Float = NavaCornerScale.DEFAULT,
    style: NavaDesignStyle = NavaDesignStyle.ImmersiveAudio,
): NavaShapes {
    val factor = NavaCornerScale.clamp(scale)
    val base = style.radiusBase()
    fun step(value: Float): Dp = (value * factor).dp
    return NavaShapes(
        scale = factor,
        xs = step(base.xs),
        small = step(base.sm),
        medium = step(base.md),
        large = step(base.lg),
        xl = step(base.xl),
        pill = NavaTokens.Radius.pill,
        full = NavaTokens.Radius.pill,
    )
}

data class NavaSpacingScale(
    val xs: Dp,
    val sm: Dp,
    val md: Dp,
    val lg: Dp,
    val xl: Dp,
    val xxl: Dp,
    val touch: Dp,
)

fun navaSpacing(
    style: NavaDesignStyle = NavaDesignStyle.ImmersiveAudio,
    density: NavaDensity = NavaDensity.Comfortable,
): NavaSpacingScale {
    val factor = style.densityFactor * density.scale
    return NavaSpacingScale(
        xs = densityStep(4f, factor),
        sm = densityStep(8f, factor),
        md = densityStep(12f, factor),
        lg = densityStep(16f, factor),
        xl = densityStep(24f, factor),
        xxl = densityStep(32f, factor),
        touch = NavaSpacing.touch,
    )
}

internal fun densityStep(base: Float, factor: Float): Dp {
    val snapped = (base * factor / 4f).roundToInt().coerceAtLeast(1) * 4
    return snapped.dp
}

/**
 * Resolved glass. Below API 31, [glassLayers] drops the blur.
 * Liquid Glass then uses an opaque scrim so text contrast still holds.
 */
data class NavaGlass(
    val intensity: Float,
    val blur: Dp,
    val scrimAlpha: Float,
    val borderAlpha: Float,
    val gradientTopAlpha: Float,
    val gradientBottomAlpha: Float,
    val opaqueWithoutBlur: Boolean = false,
)

fun navaGlass(
    intensity: Float = NavaGlassIntensity.DEFAULT,
    style: NavaDesignStyle = NavaDesignStyle.ImmersiveAudio,
): NavaGlass {
    val value = NavaGlassIntensity.clamp(intensity)
    if (style == NavaDesignStyle.LiquidGlass) {
        val scrim = (1f - 0.85f * value).coerceIn(0.15f, 1f)
        val border = (0.20f * value).coerceIn(0f, 0.20f)
        return NavaGlass(
            intensity = value,
            blur = NavaTokens.Glass.blur * value,
            scrimAlpha = scrim,
            borderAlpha = border,
            gradientTopAlpha = (scrim + 0.04f).coerceIn(0f, 1f),
            gradientBottomAlpha = (scrim - 0.03f).coerceIn(0f, 1f),
            opaqueWithoutBlur = true,
        )
    }
    if (value <= 0f) {
        return NavaGlass(
            intensity = 0f,
            blur = 0.dp,
            scrimAlpha = 1f,
            borderAlpha = 0f,
            gradientTopAlpha = 1f,
            gradientBottomAlpha = 1f,
        )
    }
    if (value == NavaGlassIntensity.RECIPE) {
        return NavaGlass(
            intensity = value,
            blur = NavaTokens.Glass.blur,
            scrimAlpha = NavaTokens.Glass.surfaceAlpha,
            borderAlpha = NavaTokens.Glass.borderAlpha,
            gradientTopAlpha = NavaTokens.Glass.gradientTopAlpha,
            gradientBottomAlpha = NavaTokens.Glass.gradientBottomAlpha,
        )
    }
    val factor = value / NavaGlassIntensity.RECIPE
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
 * What the shell should paint. Below API 31 the blur radius is zero.
 * Liquid Glass becomes an opaque solid so the scrim still meets contrast.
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
    val blurAllowed = render == GlassRender.Blur
    val opaque = !blurAllowed && glass.opaqueWithoutBlur
    return GlassLayers(
        render = if (blurAllowed) GlassRender.Blur else GlassRender.Scrim,
        blur = if (blurAllowed) glass.blur else 0.dp,
        scrimAlpha = if (opaque) 1f else glass.scrimAlpha,
        borderAlpha = glass.borderAlpha,
        gradientTopAlpha = if (opaque) 1f else glass.gradientTopAlpha,
        gradientBottomAlpha = if (opaque) 1f else glass.gradientBottomAlpha,
    )
}

data class NavaMotion(
    val pressMs: Int = 150,
    val emphasizedMs: Int = 280,
    val mediumMs: Int = 280,
    val longMs: Int = 400,
    val emphasizedEasing: Easing = FastOutSlowInEasing,
    val reduceMotion: Boolean = false,
    val shortMs: Int = 200,
    val exitMs: Int = 180,
    val staggerMs: Int = 30,
    val skeletonMs: Int = 1400,
    val snackbarMs: Int = 4000,
    val intensity: Float = NavaAnimationIntensity.DEFAULT,
    val pressScale: Float = 0.96f,
    val pressOpacity: Float = 1f,
    val pressDamping: Float = 1f,
    val pressStiffness: Float = 800f,
    val snapDamping: Float = 0.82f,
    val snapStiffness: Float = 400f,
    val sheetDamping: Float = 0.86f,
    val sheetStiffness: Float = 320f,
    val useSpring: Boolean = true,
) {
    /** Intensity first, then 0 when motion is reduced or intensity is off. */
    fun durationMs(baseMs: Int): Int {
        if (reduceMotion || intensity <= 0f) return 0
        return (baseMs * intensity).roundToInt()
    }

    fun springActive(): Boolean = useSpring && durationMs(pressMs) > 0
}

fun navaMotion(
    style: NavaDesignStyle = NavaDesignStyle.ImmersiveAudio,
    intensity: Float = NavaAnimationIntensity.DEFAULT,
    reduceMotion: Boolean = false,
): NavaMotion {
    val amount = NavaAnimationIntensity.clamp(intensity)
    val softened = amount > 0f && amount <= NavaAnimationIntensity.REDUCED
    val cupertino = style == NavaDesignStyle.Cupertino
    return NavaMotion(
        intensity = amount,
        reduceMotion = reduceMotion,
        pressScale = when (style) {
            NavaDesignStyle.Fluent2 -> 1f
            NavaDesignStyle.Bento -> 1.02f
            else -> 0.96f
        },
        pressOpacity = if (style == NavaDesignStyle.Fluent2) 0.88f else 1f,
        pressDamping = 1f,
        useSpring = style != NavaDesignStyle.DarkMinimal,
        sheetDamping = if (cupertino && !softened) 0.86f else 1f,
        sheetStiffness = if (cupertino && !softened) 320f else 800f,
    )
}

val LocalNavaShapes = staticCompositionLocalOf { navaShapes() }
val LocalNavaGlass = staticCompositionLocalOf { navaGlass() }
val LocalNavaMotion = staticCompositionLocalOf { navaMotion() }
