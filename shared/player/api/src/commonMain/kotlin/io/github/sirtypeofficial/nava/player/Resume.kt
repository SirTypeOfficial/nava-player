// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

data class ResumeState(
    val mediaIds: List<String>,
    val index: Int,
    val positionMs: Long,
)

object ResumeCodec {
    const val MAX_ITEMS = 5_000

    fun encode(state: ResumeState): String {
        if (state.mediaIds.isEmpty()) return ""
        val (ids, index) = window(state.mediaIds, state.index)
        if (ids.isEmpty() || index !in ids.indices) return ""
        return buildString {
            append("1\n")
            append(index)
            append('\n')
            append(state.positionMs.coerceAtLeast(0))
            append('\n')
            ids.forEach { id ->
                append(id.replace("\n", ""))
                append('\n')
            }
        }
    }

    fun decode(raw: String): ResumeState? {
        if (raw.isBlank()) return null
        val parts = raw.split('\n')
        if (parts.firstOrNull() != "1") return null
        val index = parts.getOrNull(1)?.toIntOrNull() ?: return null
        val position = parts.getOrNull(2)?.toLongOrNull() ?: return null
        if (position < 0) return null
        val ids = parts.drop(3).filter { it.isNotEmpty() }.take(MAX_ITEMS)
        if (ids.isEmpty() || index !in ids.indices) return null
        return ResumeState(ids, index, position)
    }

    internal fun window(ids: List<String>, index: Int): Pair<List<String>, Int> {
        if (ids.isEmpty()) return emptyList<String>() to 0
        val current = index.coerceIn(0, ids.lastIndex)
        if (ids.size <= MAX_ITEMS) return ids to current
        val start = (current - MAX_ITEMS / 2).coerceIn(0, ids.size - MAX_ITEMS)
        return ids.subList(start, start + MAX_ITEMS) to (current - start)
    }
}

object ResumeThrottle {
    const val INTERVAL_MS = 5_000L

    fun shouldWrite(lastWriteMs: Long, nowMs: Long, pauseOrStop: Boolean): Boolean {
        if (pauseOrStop) return true
        return nowMs - lastWriteMs >= INTERVAL_MS
    }
}
