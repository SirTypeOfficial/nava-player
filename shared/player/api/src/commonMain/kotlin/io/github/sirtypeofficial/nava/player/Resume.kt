// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

data class ResumeState(
    val mediaIds: List<String>,
    val index: Int,
    val positionMs: Long,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.Off,
)

object ResumeCodec {
    const val MAX_ITEMS = 5_000

    fun encode(state: ResumeState): String {
        if (state.mediaIds.isEmpty()) return ""
        val (ids, index) = window(state.mediaIds, state.index)
        if (ids.isEmpty() || index !in ids.indices) return ""
        return buildString {
            append("2\n")
            append(index)
            append('\n')
            append(state.positionMs.coerceAtLeast(0))
            append('\n')
            append(if (state.shuffle) '1' else '0')
            append('\n')
            append(state.repeat.storageKey())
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
        val version = parts.firstOrNull()
        if (version != "1" && version != "2") return null
        val index = parts.getOrNull(1)?.toIntOrNull() ?: return null
        val position = parts.getOrNull(2)?.toLongOrNull() ?: return null
        if (position < 0) return null
        val shuffle: Boolean
        val repeat: RepeatMode
        val idStart: Int
        if (version == "1") {
            shuffle = false
            repeat = RepeatMode.Off
            idStart = 3
        } else {
            val flag = parts.getOrNull(3) ?: return null
            if (flag != "0" && flag != "1") return null
            shuffle = flag == "1"
            repeat = repeatModeOf(parts.getOrNull(4)) ?: return null
            idStart = 5
        }
        val ids = parts.drop(idStart).filter { it.isNotEmpty() }.take(MAX_ITEMS)
        if (ids.isEmpty() || index !in ids.indices) return null
        return ResumeState(ids, index, position, shuffle, repeat)
    }

    internal fun window(ids: List<String>, index: Int): Pair<List<String>, Int> {
        if (ids.isEmpty()) return emptyList<String>() to 0
        val current = index.coerceIn(0, ids.lastIndex)
        if (ids.size <= MAX_ITEMS) return ids to current
        val start = (current - MAX_ITEMS / 2).coerceIn(0, ids.size - MAX_ITEMS)
        return ids.subList(start, start + MAX_ITEMS) to (current - start)
    }
}

private fun RepeatMode.storageKey(): String = when (this) {
    RepeatMode.Off -> "off"
    RepeatMode.All -> "all"
    RepeatMode.One -> "one"
}

private fun repeatModeOf(value: String?): RepeatMode? = when (value) {
    "off" -> RepeatMode.Off
    "all" -> RepeatMode.All
    "one" -> RepeatMode.One
    else -> null
}

object ResumeThrottle {
    const val INTERVAL_MS = 5_000L

    fun shouldWrite(lastWriteMs: Long, nowMs: Long, pauseOrStop: Boolean): Boolean {
        if (pauseOrStop) return true
        return nowMs - lastWriteMs >= INTERVAL_MS
    }
}
