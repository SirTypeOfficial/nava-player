// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

/** Songs the user played from search results, newest first, stored as copy ids. */
object SearchPicks {
    const val LIMIT: Int = 50

    fun remember(current: List<String>, copyId: String, limit: Int = LIMIT): List<String> {
        val id = copyId.trim()
        if (id.isEmpty()) return current
        return (listOf(id) + current.filter { it != id }).take(limit)
    }

    fun remove(current: List<String>, copyId: String): List<String> = current.filter { it != copyId }
}
