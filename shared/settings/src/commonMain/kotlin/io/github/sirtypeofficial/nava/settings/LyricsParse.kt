// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import io.github.sirtypeofficial.nava.model.SourceKind

data class LyricLine(val timeMs: Long?, val text: String)

data class Lyrics(
    val lines: List<LyricLine>,
    val synced: Boolean,
    val fromLrcLib: Boolean = false,
    val instrumental: Boolean = false,
)

fun interface TrackLyricsReader {
    suspend fun read(source: SourceKind, copyId: String, displayPath: String): String?
}

private val metadataLine = Regex("""^\[([A-Za-z]+)\s*:(.*)]$""")
private val offsetValue = Regex("""([+-]?\d+)\s*(?:ms)?""", RegexOption.IGNORE_CASE)

/**
 * Parses LRC or plain text. A positive `[offset:+ms]` is added to every stamp
 * (the line shows later). Metadata tags other than offset are dropped.
 * Synced lines are sorted by time; equal times keep their original order.
 * Text with no stamps stays unsynced, with blank edges removed.
 */
fun parseLrc(raw: String): Lyrics? {
    val text = raw.trimStart('\uFEFF').replace("\r\n", "\n").replace('\r', '\n')
    val drafts = mutableListOf<LyricLine>()
    var sawTime = false
    var offset = 0L
    for (physical in text.split('\n')) {
        val line = physical.trim()
        if (line.isEmpty()) {
            drafts += LyricLine(timeMs = null, text = "")
            continue
        }
        val (stamps, rest) = takeLeadingTimestamps(line)
        if (stamps.isNotEmpty()) {
            sawTime = true
            val body = rest.trim()
            for (stamp in stamps) drafts += LyricLine(timeMs = stamp, text = body)
            continue
        }
        val meta = metadataLine.matchEntire(line)
        if (meta != null) {
            if (meta.groupValues[1].equals("offset", ignoreCase = true)) {
                parseOffset(meta.groupValues[2])?.let { offset = it }
            }
            continue
        }
        drafts += LyricLine(timeMs = null, text = line)
    }
    val lines = if (sawTime) {
        drafts.mapNotNull { draft ->
            val time = draft.timeMs ?: return@mapNotNull null
            draft.copy(timeMs = time + offset)
        }.sortedBy { it.timeMs }
    } else {
        trimBlankEdges(drafts)
    }
    if (lines.isEmpty()) return null
    return Lyrics(lines = lines, synced = sawTime)
}

/**
 * Last line whose time is at or before [positionMs], or -1 when the playhead
 * is before the first stamp. [lines] must be sorted by time. Unsynced lines
 * (a null time) return -1.
 */
fun currentLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
    if (lines.isEmpty() || lines.first().timeMs == null) return -1
    var low = 0
    var high = lines.lastIndex
    var found = -1
    while (low <= high) {
        val mid = (low + high) ushr 1
        val time = lines[mid].timeMs ?: return -1
        if (time <= positionMs) {
            found = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return found
}

private fun takeLeadingTimestamps(line: String): Pair<List<Long>, String> {
    val stamps = mutableListOf<Long>()
    var rest = line
    while (rest.startsWith('[')) {
        val close = rest.indexOf(']')
        if (close < 0) break
        val stamp = parseStamp(rest.substring(1, close)) ?: break
        stamps += stamp
        rest = rest.substring(close + 1)
    }
    return stamps to rest
}

private fun parseStamp(inner: String): Long? {
    val parts = inner.split(':')
    if (parts.size !in 2..3) return null
    val minutes = parts[0].toLongOrNull() ?: return null
    if (minutes < 0) return null
    val secField = parts[1]
    val seconds: Long
    val fraction: String?
    if ('.' in secField) {
        if (parts.size != 2) return null
        val bits = secField.split('.', limit = 2)
        seconds = bits[0].toLongOrNull() ?: return null
        fraction = bits.getOrNull(1)
    } else if (parts.size == 3) {
        seconds = secField.toLongOrNull() ?: return null
        fraction = parts[2]
    } else {
        seconds = secField.toLongOrNull() ?: return null
        fraction = null
    }
    if (seconds !in 0..59) return null
    if (fraction != null && (fraction.isEmpty() || fraction.length > 3 || fraction.any { !it.isDigit() })) {
        return null
    }
    var ms = minutes * 60_000L + seconds * 1_000L
    if (fraction != null) {
        val value = fraction.toLong()
        var denom = 1L
        repeat(fraction.length) { denom *= 10L }
        ms += (value * 1_000L + denom / 2L) / denom
    }
    return ms
}

private fun parseOffset(raw: String): Long? {
    val match = offsetValue.matchEntire(raw.trim()) ?: return null
    return match.groupValues[1].toLongOrNull()
}

private fun trimBlankEdges(lines: List<LyricLine>): List<LyricLine> {
    var start = 0
    var end = lines.size
    while (start < end && lines[start].text.isBlank()) start++
    while (end > start && lines[end - 1].text.isBlank()) end--
    if (start == 0 && end == lines.size) return lines
    return lines.subList(start, end).toList()
}
