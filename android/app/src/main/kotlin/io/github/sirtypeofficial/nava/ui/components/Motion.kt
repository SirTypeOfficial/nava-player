// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import android.content.ContentResolver
import android.provider.Settings
import androidx.compose.runtime.Composable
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
