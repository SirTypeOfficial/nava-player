// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import io.github.sirtypeofficial.nava.model.TextFold
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

enum class ReplayGainMode {
    Off,
    Track,
    Album,
}

enum class MinTrackDuration(val seconds: Int) {
    Off(0),
    Sec10(10),
    Sec30(30),
    Sec60(60),
    ;

    val millis: Long get() = seconds * 1_000L
}

data class ReplayGainTags(
    val trackGainDb: Float? = null,
    val trackPeak: Float? = null,
    val albumGainDb: Float? = null,
    val albumPeak: Float? = null,
)

data class AudioSettings(
    val replayGain: ReplayGainMode = ReplayGainMode.Off,
    val preampDb: Float = 0f,
    val preventClipping: Boolean = true,
    val equalizerEnabled: Boolean = false,
    val equalizerPreset: Int = 0,
    val equalizerBands: List<Int> = emptyList(),
    val skipSilence: Boolean = false,
    val speed: Float = 1f,
    val pitch: Float = 1f,
    val crossfadeSeconds: Int = 0,
    /** Used only when ReplayGain is on and the active tag is missing. Default on. */
    val normalizeUntagged: Boolean = true,
)

data class EqualizerCatalog(
    val presets: List<String> = emptyList(),
    val bandCount: Int = 0,
    val levelMin: Int = -1_500,
    val levelMax: Int = 1_500,
)

data class SleepTimerPreference(
    val minutes: Int = 30,
    val endOfTrack: Boolean = false,
    val fade: Boolean = false,
)

fun SleepTimerPreference.normalized(): SleepTimerPreference = copy(
    minutes = minutes.coerceIn(1, 360),
)

data class LibraryScanFilter(
    val minDuration: MinTrackDuration = MinTrackDuration.Sec30,
    val includeFolders: Set<String> = emptySet(),
    val excludeFolders: Set<String> = emptySet(),
)

fun ReplayGainMode.storageKey(): String = when (this) {
    ReplayGainMode.Off -> "off"
    ReplayGainMode.Track -> "track"
    ReplayGainMode.Album -> "album"
}

fun replayGainModeOf(value: String?): ReplayGainMode = when (value) {
    "track" -> ReplayGainMode.Track
    "album" -> ReplayGainMode.Album
    else -> ReplayGainMode.Off
}

fun MinTrackDuration.storageKey(): String = when (this) {
    MinTrackDuration.Off -> "off"
    MinTrackDuration.Sec10 -> "10"
    MinTrackDuration.Sec30 -> "30"
    MinTrackDuration.Sec60 -> "60"
}

fun minTrackDurationOf(value: String?): MinTrackDuration = when (value) {
    "off" -> MinTrackDuration.Off
    "10" -> MinTrackDuration.Sec10
    "60" -> MinTrackDuration.Sec60
    else -> MinTrackDuration.Sec30
}

fun clampPreamp(db: Float): Float = db.coerceIn(-6f, 6f)

fun clampRate(value: Float): Float = value.coerceIn(0.5f, 2f)

fun AudioSettings.normalized(): AudioSettings = copy(
    preampDb = clampPreamp(preampDb),
    speed = clampRate(speed),
    pitch = clampRate(pitch),
    equalizerBands = equalizerBands.map { it.coerceIn(-1_500, 1_500) },
    crossfadeSeconds = clampCrossfadeSeconds(crossfadeSeconds),
)

fun preampToStored(db: Float): Int = (clampPreamp(db) * 100f).roundToInt()

fun rateToStored(value: Float): Int = (clampRate(value) * 1_000f).roundToInt().coerceIn(500, 2_000)

const val LOUDNESS_TARGET_LUFS = -18.0

/**
 * ReplayGain adjustment in dB. Off keeps unity. A missing tag keeps unity until
 * [measuredLufs] is set and [normalizeUntagged] is on. Then gain is
 * [LOUDNESS_TARGET_LUFS] minus the measurement, clamped to -12..+6 dB.
 * Peak is linear full-scale amplitude. With clipping prevention, a known peak
 * lowers gain so peak * 10^(gain/20) stays at or under 1. Untagged measurements
 * have no peak; [replayGainVolume] still refuses to boost the player above 1.
 */
fun replayGainDb(
    mode: ReplayGainMode,
    preampDb: Float,
    preventClipping: Boolean,
    tags: ReplayGainTags,
    measuredLufs: Double? = null,
    normalizeUntagged: Boolean = true,
): Float {
    if (mode == ReplayGainMode.Off) return 0f
    val tagged = when (mode) {
        ReplayGainMode.Track -> tags.trackGainDb
        ReplayGainMode.Album -> tags.albumGainDb ?: tags.trackGainDb
        ReplayGainMode.Off -> null
    }
    val gain = tagged ?: untaggedLoudnessGainDb(measuredLufs, normalizeUntagged) ?: return 0f
    val peak = if (tagged != null) {
        when (mode) {
            ReplayGainMode.Album -> tags.albumPeak ?: tags.trackPeak
            else -> tags.trackPeak
        }
    } else {
        null
    }
    var total = gain + clampPreamp(preampDb)
    if (preventClipping && peak != null && peak > 0f) {
        val limit = (-20.0 * log10(peak.toDouble())).toFloat()
        if (total > limit) total = limit
    }
    if (tagged == null && preventClipping && total > 0f) {
        // No stored peak. Clipping prevention treats that as full scale, so the
        // sum cannot go positive. replayGainVolume also refuses a boost above 1.
        total = 0f
    }
    return total
}

/** Target minus measurement, or null when normalization does not apply. */
fun untaggedLoudnessGainDb(measuredLufs: Double?, enabled: Boolean): Float? {
    if (!enabled || measuredLufs == null || !measuredLufs.isFinite()) return null
    return (LOUDNESS_TARGET_LUFS - measuredLufs).toFloat().coerceIn(-12f, 6f)
}

/** Player volume in 0..1. Boost above unity is clamped; the player volume cannot exceed 1. */
fun replayGainVolume(db: Float): Float = 10.0.pow(db / 20.0).toFloat().coerceIn(0f, 1f)

fun normalizeFolder(path: String): String = path.trim().replace('\\', '/').trim('/')

fun parentFolder(displayPath: String): String = normalizeFolder(displayPath.substringBeforeLast('/', ""))

fun relativeFolderFromDocumentId(documentId: String): String? {
    val path = documentId.substringAfter(':', documentId)
    return normalizeFolder(path).ifBlank { null }
}

fun LibraryScanFilter.normalized(): LibraryScanFilter = copy(
    includeFolders = includeFolders.map(::normalizeFolder).filter { it.isNotEmpty() }.toSet(),
    excludeFolders = excludeFolders.map(::normalizeFolder).filter { it.isNotEmpty() }.toSet(),
)

fun folderSelected(folder: String, selected: String): Boolean {
    val current = normalizeFolder(folder)
    val wanted = normalizeFolder(selected)
    if (current.isEmpty() || wanted.isEmpty()) return false
    return current == wanted ||
        current.startsWith("$wanted/") ||
        current.endsWith("/$wanted") ||
        current.contains("/$wanted/")
}

/**
 * Empty include keeps every folder. Exclude wins when a folder is in both lists.
 * This does not delete files.
 */
fun scanAccepts(
    durationMs: Long,
    relativeFolder: String,
    filter: LibraryScanFilter,
    forceInclude: Boolean = false,
): Boolean {
    val rules = filter.normalized()
    // A missing MediaStore duration is 0 or null. Keep the row and read the duration later.
    if (durationMs > 0L && durationMs < rules.minDuration.millis) return false
    if (rules.excludeFolders.any { folderSelected(relativeFolder, it) }) return false
    if (forceInclude) return true
    if (rules.includeFolders.isEmpty()) return true
    return rules.includeFolders.any { folderSelected(relativeFolder, it) }
}

fun encodeBands(levels: List<Int>): String = levels.joinToString(",")

fun decodeBands(raw: String?): List<Int> =
    raw?.split(',')?.mapNotNull { it.toIntOrNull() }.orEmpty()

fun encodePresets(names: List<String>): String = names.joinToString("\u001f")

fun decodePresets(raw: String?): List<String> =
    raw?.split('\u001f')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

/** Live probe wins. A saved catalog is used only when the probe returned nothing. */
fun resolvedEqualizerCatalog(cached: EqualizerCatalog, live: EqualizerCatalog?): EqualizerCatalog? {
    if (live != null && (live.presets.isNotEmpty() || live.bandCount > 0)) return live
    if (cached.presets.isNotEmpty() || cached.bandCount > 0) return cached
    return null
}

const val SEARCH_HISTORY_LIMIT = 10

fun rememberSearchQuery(history: List<String>, query: String): List<String> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return history
    return (listOf(trimmed) + history.filterNot { sameSearchQuery(it, trimmed) }).take(SEARCH_HISTORY_LIMIT)
}

fun removeSearchQuery(history: List<String>, query: String): List<String> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return history
    return history.filterNot { sameSearchQuery(it, trimmed) }
}

/**
 * Newest-first history. Drops an entry that is a strict prefix of a newer entry
 * (case and diacritics ignored), and drops a diacritic-duplicate of a newer entry.
 * Used once for histories that were saved on every keystroke.
 */
fun dropSearchPrefixesOfNewer(history: List<String>): List<String> {
    val kept = ArrayList<String>(history.size)
    for (entry in history) {
        val trimmed = entry.trim()
        if (trimmed.isEmpty()) continue
        val duplicate = kept.any { sameSearchQuery(it, trimmed) }
        val prefixOfNewer = kept.any { isStrictSearchPrefix(trimmed, it) }
        if (!duplicate && !prefixOfNewer) kept += trimmed
    }
    return kept
}

fun searchHistoryForDisplay(history: List<String>, migrated: Boolean): List<String> {
    val source = if (migrated) history else dropSearchPrefixesOfNewer(history)
    return source.take(SEARCH_HISTORY_LIMIT)
}

internal fun sameSearchQuery(a: String, b: String): Boolean {
    val left = TextFold.fold(a.trim())
    val right = TextFold.fold(b.trim())
    if (left.isEmpty() && right.isEmpty()) return a.trim().equals(b.trim(), ignoreCase = true)
    return left.isNotEmpty() && left == right
}

private fun isStrictSearchPrefix(shorter: String, longer: String): Boolean {
    val small = TextFold.fold(shorter.trim())
    val big = TextFold.fold(longer.trim())
    if (small.isEmpty() || big.isEmpty()) return false
    return big.startsWith(small) && big != small
}

fun encodeSearchHistory(queries: List<String>): String = queries.joinToString("\u001f")

fun decodeSearchHistory(raw: String?): List<String> =
    raw?.split('\u001f')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
