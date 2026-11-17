// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import io.github.sirtypeofficial.nava.settings.LyricLine
import io.github.sirtypeofficial.nava.settings.Lyrics

enum class LyricsPhase { Closed, Loading, Ready, Empty }

data class LyricsUiState(
    val phase: LyricsPhase = LyricsPhase.Closed,
    val copyId: String? = null,
    val lines: List<LyricLine> = emptyList(),
    val synced: Boolean = false,
    val fromLrcLib: Boolean = false,
    val instrumental: Boolean = false,
)

internal sealed interface LyricsHit {
    data object Miss : LyricsHit
    data class Hit(val lyrics: Lyrics?) : LyricsHit
}

internal class LyricsCache(private val capacity: Int = 24) {
    private val map = LinkedHashMap<String, Lyrics?>()
    private val order = ArrayDeque<String>()

    fun lookup(key: String): LyricsHit {
        if (!map.containsKey(key)) return LyricsHit.Miss
        order.remove(key)
        order.add(key)
        return LyricsHit.Hit(map[key])
    }

    fun put(key: String, lyrics: Lyrics?) {
        if (map.containsKey(key)) order.remove(key)
        map[key] = lyrics
        order.add(key)
        while (order.size > capacity) {
            map.remove(order.removeAt(0))
        }
    }
}
