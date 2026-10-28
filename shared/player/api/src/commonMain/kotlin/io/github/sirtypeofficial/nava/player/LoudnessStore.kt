// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

/** One measured track. The list order is oldest first. */
data class LoudnessEntry(
    val mediaId: String,
    val lufs: Double,
)

interface LoudnessStore {
    fun get(mediaId: String): Double?

    fun remember(mediaId: String, lufs: Double)
}

const val LOUDNESS_CAP = 5_000
const val LOUDNESS_MIN_PLAYED_MS = 30_000L

fun shouldRememberLoudness(playedMs: Long, naturalEnd: Boolean, lufs: Double?): Boolean {
    if (lufs == null || !lufs.isFinite()) return false
    return naturalEnd || playedMs >= LOUDNESS_MIN_PLAYED_MS
}

/**
 * Text log, one entry per line: `index`, integrated LUFS, media id, separated by tabs.
 * The id may contain tabs. Blank and corrupt lines are skipped. A later line for the
 * same id replaces the earlier one.
 */
fun decodeLoudnessLog(raw: String): List<LoudnessEntry> {
    if (raw.isEmpty()) return emptyList()
    val out = ArrayList<LoudnessEntry>()
    for (line in raw.split('\n')) {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) continue
        val parts = trimmed.split('\t', limit = 3)
        if (parts.size < 3) continue
        val lufs = parts[1].toDoubleOrNull() ?: continue
        if (!lufs.isFinite()) continue
        val id = parts[2].trim()
        if (id.isEmpty()) continue
        val existing = out.indexOfFirst { it.mediaId == id }
        if (existing >= 0) out.removeAt(existing)
        out.add(LoudnessEntry(id, lufs))
    }
    return out
}

fun encodeLoudnessLog(entries: List<LoudnessEntry>): String {
    if (entries.isEmpty()) return ""
    return buildString {
        entries.forEachIndexed { index, entry ->
            val id = entry.mediaId.replace("\n", "").replace("\r", "")
            if (id.isEmpty() || !entry.lufs.isFinite()) return@forEachIndexed
            append(index)
            append('\t')
            append(entry.lufs)
            append('\t')
            append(id)
            append('\n')
        }
    }
}

/** Moves [mediaId] to the newest slot and drops the oldest rows past [cap]. */
fun rememberLoudness(
    entries: List<LoudnessEntry>,
    mediaId: String,
    lufs: Double,
    cap: Int = LOUDNESS_CAP,
): List<LoudnessEntry> {
    val id = mediaId.replace("\n", "").replace("\r", "")
    if (id.isEmpty() || !lufs.isFinite()) return entries
    val kept = entries.filterNot { it.mediaId == id }
    val next = kept + LoudnessEntry(id, lufs)
    val limit = cap.coerceAtLeast(1)
    return if (next.size <= limit) next else next.takeLast(limit)
}
