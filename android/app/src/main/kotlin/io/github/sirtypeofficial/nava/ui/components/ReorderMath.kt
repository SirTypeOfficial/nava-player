// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

internal fun reorderTarget(from: Int, to: Int, size: Int): Int? {
    if (size < 2 || from !in 0 until size) return null
    val clamped = to.coerceIn(0, size - 1)
    return clamped.takeUnless { it == from }
}

internal fun dragStep(offsetPx: Float, rowHeightPx: Float): Int {
    if (rowHeightPx <= 0f) return 0
    return (offsetPx / rowHeightPx).toInt()
}
