// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.ui.unit.Dp

/**
 * Home shelf sizes. Density scales every step on the 4dp grid.
 * [rowMin] never drops below the 48dp touch floor.
 * Comfortable bases: row art 48, row height 64, recently-played width 200,
 * pinned width 320, other-shelf card 112, greeting wash 160.
 */
const val HOME_WASH_ALPHA = 0.45f

data class NavaHomeMetrics(
    val rowArt: Dp,
    val rowMin: Dp,
    val trackRowWidth: Dp,
    val pinnedRowWidth: Dp,
    val card: Dp,
    val wash: Dp,
)

fun navaHomeMetrics(
    style: NavaDesignStyle = NavaDesignStyle.ImmersiveAudio,
    density: NavaDensity = NavaDensity.Comfortable,
): NavaHomeMetrics {
    val factor = style.densityFactor * density.scale
    val rowMin = densityStep(64f, factor)
    return NavaHomeMetrics(
        rowArt = densityStep(48f, factor),
        rowMin = if (rowMin < NavaSpacing.touch) NavaSpacing.touch else rowMin,
        trackRowWidth = densityStep(200f, factor),
        pinnedRowWidth = densityStep(320f, factor),
        card = densityStep(112f, factor),
        wash = densityStep(160f, factor),
    )
}
