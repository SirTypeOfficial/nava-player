// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.home

internal const val JUMP_BACK_CAP = 8

/**
 * Pairs jump-back tiles into full rows. An odd leftover is one spanning tile
 * (a single index range), never a half-width cell.
 */
internal fun jumpBackPairs(count: Int, limit: Int = JUMP_BACK_CAP): List<IntRange> {
    val shown = count.coerceAtLeast(0).coerceAtMost(limit)
    if (shown == 0) return emptyList()
    val rows = ArrayList<IntRange>((shown + 1) / 2)
    var index = 0
    while (index < shown) {
        val end = if (index + 1 < shown) index + 1 else index
        rows += index..end
        index = end + 1
    }
    return rows
}
