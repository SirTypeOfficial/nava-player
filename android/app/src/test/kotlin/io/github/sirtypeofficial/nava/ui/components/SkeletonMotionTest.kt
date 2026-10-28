// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkeletonMotionTest {
    @Test
    fun shimmerStopsWhenAnimatorScaleIsOff() {
        assertFalse(skeletonShimmers(reducedMotion = true))
        assertTrue(skeletonShimmers(reducedMotion = false))
    }
}
