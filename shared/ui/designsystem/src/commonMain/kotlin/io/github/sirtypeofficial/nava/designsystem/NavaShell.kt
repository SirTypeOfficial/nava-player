// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.ui.unit.dp

/**
 * Shell sizes that density does not scale.
 * [navBar] is the content height, before the navigation-bar inset.
 * Touch targets stay on [NavaSpacing.touch].
 */
object NavaShell {
    val navBar = 56.dp
    val miniPlayer = 64.dp
    val icon = 24.dp
    val indicatorWidth = 32.dp
    val indicatorHeight = 3.dp
    val tonalIndicator = 32.dp
    val searchVisual = 40.dp
    val progress = 2.dp

    /** At this font scale and above, nav labels hide and the content description stays. */
    const val LABEL_HIDE_FONT_SCALE = 1.3f
}

/** Pressed ripple strengths. Tuned once for every Material control. */
object NavaRipple {
    const val pressed = 0.16f
    const val focused = 0.16f
    const val dragged = 0.12f
    const val hovered = 0.08f
}
