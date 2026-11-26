// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class NavaStyleTest {
    @Test
    fun defaultsMatchImmersiveAudio() {
        val settings = ThemeSettings()
        assertEquals(NavaCornerScale.DEFAULT, settings.cornerScale)
        assertEquals(NavaGlassIntensity.DEFAULT, settings.glassIntensity)
        assertEquals(0f, settings.glassIntensity)
        assertFalse(settings.reduceMotion)
        assertEquals(NavaDesignStyle.ImmersiveAudio, settings.style)

        val shapes = navaShapes(settings.cornerScale, settings.style)
        assertEquals(1f, shapes.scale)
        assertEquals(4.dp, shapes.xs)
        assertEquals(8.dp, shapes.small)
        assertEquals(12.dp, shapes.medium)
        assertEquals(16.dp, shapes.large)
        assertEquals(24.dp, shapes.xl)
        assertEquals(NavaTokens.Radius.pill, shapes.pill)
        assertEquals(shapes.pill, shapes.full)

        val glass = navaGlass(settings.glassIntensity, settings.style)
        assertEquals(0f, glass.intensity)
        assertEquals(0.dp, glass.blur)
        assertEquals(1f, glass.scrimAlpha)

        val recipe = navaGlass(NavaGlassIntensity.RECIPE)
        assertEquals(0.6f, recipe.intensity)
        assertEquals(NavaTokens.Glass.blur, recipe.blur)
        assertEquals(NavaTokens.Glass.surfaceAlpha, recipe.scrimAlpha)
        assertEquals(NavaTokens.Glass.borderAlpha, recipe.borderAlpha)
        assertEquals(NavaTokens.Glass.gradientTopAlpha, recipe.gradientTopAlpha)
        assertEquals(NavaTokens.Glass.gradientBottomAlpha, recipe.gradientBottomAlpha)

        val motion = navaMotion()
        assertEquals(150, motion.pressMs)
        assertEquals(200, motion.shortMs)
        assertEquals(180, motion.exitMs)
        assertEquals(280, motion.emphasizedMs)
        assertEquals(280, motion.mediumMs)
        assertEquals(400, motion.longMs)
        assertEquals(30, motion.staggerMs)
        assertEquals(1400, motion.skeletonMs)
        assertEquals(4000, motion.snackbarMs)
        assertEquals(FastOutSlowInEasing, motion.emphasizedEasing)
        assertFalse(motion.reduceMotion)
        assertEquals(280, motion.durationMs(280))
        assertEquals(0, navaMotion(reduceMotion = true).durationMs(280))
    }

    @Test
    fun artworkBlurFollowsTheSliderAndDropsBelowApi31() {
        assertEquals(0f, artworkBlurRadius(0f))
        assertEquals(0.6f * ARTWORK_BLUR_MAX_DP, artworkBlurRadius(0.6f))
        assertEquals(ARTWORK_BLUR_MAX_DP, artworkBlurRadius(2f))
        assertEquals(0f, artworkBackdropBlur(0.6f, 30))
        assertEquals(0.6f * ARTWORK_BLUR_MAX_DP, artworkBackdropBlur(0.6f, 31))
    }

    @Test
    fun cornerScaleAndGlassIntensityClamp() {
        assertEquals(NavaCornerScale.MIN, NavaCornerScale.clamp(0f))
        assertEquals(NavaCornerScale.MAX, NavaCornerScale.clamp(4f))
        assertEquals(NavaCornerScale.COMPACT, navaShapes(0.1f).scale)
        assertEquals(4.dp, navaShapes(0.1f).small)
        assertEquals(NavaCornerScale.ROUNDED, navaShapes(9f).scale)
        assertEquals(24.dp, navaShapes(9f).large)
        assertEquals(12.dp, navaShapes(1f).medium)

        assertEquals(NavaGlassIntensity.MIN, NavaGlassIntensity.clamp(-0.4f))
        assertEquals(NavaGlassIntensity.MAX, NavaGlassIntensity.clamp(2f))
        assertEquals(0f, navaGlass(-1f).intensity)
        assertEquals(1f, navaGlass(3f).intensity)
        assertEquals(0.dp, navaGlass(0f).blur)
        assertEquals(0f, navaGlass(0f).borderAlpha)
    }

    @Test
    fun glassUsesTranslucentScrimBelowApi31AndBlurFromApi31() {
        val recipe = navaGlass(NavaGlassIntensity.RECIPE)
        val below = glassLayers(30, recipe)
        assertEquals(GlassRender.Scrim, below.render)
        assertEquals(0.dp, below.blur)
        assertEquals(NavaTokens.Glass.surfaceAlpha, below.scrimAlpha)
        assertEquals(NavaTokens.Glass.borderAlpha, below.borderAlpha)

        val at31 = glassLayers(31, recipe)
        assertEquals(GlassRender.Blur, at31.render)
        assertEquals(NavaTokens.Glass.blur, at31.blur)
        assertEquals(below.scrimAlpha, at31.scrimAlpha)
        assertEquals(GlassRender.Scrim, glassRender(26))
        assertEquals(GlassRender.Blur, glassRender(34))
    }
}
