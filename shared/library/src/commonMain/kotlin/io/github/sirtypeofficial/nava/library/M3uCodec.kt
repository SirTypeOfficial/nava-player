// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

data class M3uCopy(
    val copyId: String,
    val clusterKey: String,
    val title: String,
    val durationMs: Long,
    val location: String,
)

data class M3uImport(
    val matched: List<M3uCopy>,
    val skipped: Int,
) {
    val isError: Boolean get() = matched.isEmpty()
}

object M3uCodec {
    fun locationOf(sourceKind: String, path: String?, remoteUniqueId: String?): String? = when (sourceKind) {
        "telegram" -> remoteUniqueId?.takeIf { it.isNotBlank() }?.let { "nava://telegram/file/$it" }
        else -> path?.takeIf { it.isNotBlank() }
    }

    fun export(rows: List<M3uCopy>): String = buildString {
        append("#EXTM3U\n")
        rows.forEach { row ->
            val seconds = (row.durationMs / 1_000L).coerceAtLeast(0L)
            val title = row.title.replace('\r', ' ').replace('\n', ' ')
            append("#EXTINF:")
            append(seconds)
            append(',')
            append(title)
            append('\n')
            append(row.location)
            append('\n')
        }
    }

    fun import(text: String, library: List<M3uCopy>): M3uImport {
        val byLocation = LinkedHashMap<String, M3uCopy>()
        library.forEach { copy -> byLocation.putIfAbsent(normalize(copy.location), copy) }
        var skipped = 0
        val matched = mutableListOf<M3uCopy>()
        text.split('\n').forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEach
            val copy = byLocation[normalize(line)]
            if (copy == null) skipped += 1 else matched += copy
        }
        return M3uImport(matched, skipped)
    }

    private fun normalize(value: String): String = value.trim().removePrefix("file://").replace('\\', '/')
}
