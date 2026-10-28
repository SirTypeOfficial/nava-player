// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import android.animation.ValueAnimator
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView

const val MotionPressMs = 200
const val MotionEmphasizedMs = 280

@Composable
fun reducedMotion(): Boolean {
    val view = LocalView.current
    if (!view.isAttachedToWindow) return true
    return !ValueAnimator.areAnimatorsEnabled()
}
