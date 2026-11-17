// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

/**
 * Volumes to query. API 30+ uses every name [MediaStore.getExternalVolumeNames]
 * reports. The merged `external` volume is always included so a device that only
 * fills one of the two still returns its music. `external_primary` alone is never
 * the whole list when another volume was reported.
 */
fun volumesToQuery(apiLevel: Int, reported: Set<String>): List<String> {
    val named = if (apiLevel >= 30) {
        reported.map { it.trim() }.filter { it.isNotEmpty() && !it.equals("internal", ignoreCase = true) }.distinct().sorted()
    } else {
        emptyList()
    }
    val base = if (named.isEmpty()) listOf(VOLUME_EXTERNAL) else named
    return if (VOLUME_EXTERNAL in base) base else base + VOLUME_EXTERNAL
}

const val VOLUME_EXTERNAL: String = "external"

/**
 * SQL selection for audio rows. Duration is not part of it: a null or 0 duration
 * must survive the query and be decided later. Pending and trashed rows are excluded
 * when those columns exist.
 */
fun mediaStoreAudioSelection(pendingColumn: String?, trashedColumn: String?): String? {
    val parts = buildList {
        if (!pendingColumn.isNullOrBlank()) add("($pendingColumn = 0 OR $pendingColumn IS NULL)")
        if (!trashedColumn.isNullOrBlank()) add("($trashedColumn = 0 OR $trashedColumn IS NULL)")
    }
    return parts.joinToString(" AND ").ifBlank { null }
}

/** Music, audiobooks, and any audio MIME. A non-audio row with IS_MUSIC = 0 is not a song. */
fun isScannableAudio(isMusic: Int, isAudiobook: Int, mime: String?): Boolean {
    if (isMusic != 0) return true
    if (isAudiobook != 0) return true
    return mime?.startsWith("audio/", ignoreCase = true) == true
}

enum class RowFate { Kept, Duration, Folder, Hidden, Duplicate, Unreadable }

/**
 * Unknown duration (`<= 0`) is kept. A known duration below the minimum is dropped.
 * Unreadable wins, then duration, folder rules, hidden, and duplicates.
 */
fun fateOf(
    durationMs: Long,
    minDurationMs: Long,
    folderAccepted: Boolean,
    hidden: Boolean,
    duplicate: Boolean,
    readable: Boolean,
): RowFate {
    if (!readable) return RowFate.Unreadable
    if (durationMs > 0L && durationMs < minDurationMs) return RowFate.Duration
    if (!folderAccepted) return RowFate.Folder
    if (hidden) return RowFate.Hidden
    if (duplicate) return RowFate.Duplicate
    return RowFate.Kept
}

/** A generation match skips the scan only when the library already has copies to keep. */
fun skipGenerationMatch(storedCopies: Int, missingHash: Boolean, needsTags: Boolean): Boolean =
    storedCopies > 0 && !missingHash && !needsTags

data class ScanReport(
    val scannedAtEpochMs: Long,
    val rowsSeen: Int,
    val droppedDuration: Int,
    val droppedFolder: Int,
    val droppedHidden: Int,
    val droppedDuplicate: Int,
    val droppedUnreadable: Int,
    val kept: Int,
)

fun tallyScan(fates: List<RowFate>, scannedAtEpochMs: Long): ScanReport = ScanReport(
    scannedAtEpochMs = scannedAtEpochMs,
    rowsSeen = fates.size,
    droppedDuration = fates.count { it == RowFate.Duration },
    droppedFolder = fates.count { it == RowFate.Folder },
    droppedHidden = fates.count { it == RowFate.Hidden },
    droppedDuplicate = fates.count { it == RowFate.Duplicate },
    droppedUnreadable = fates.count { it == RowFate.Unreadable },
    kept = fates.count { it == RowFate.Kept },
)

fun ScanReport.encode(): String = listOf(
    scannedAtEpochMs,
    rowsSeen,
    droppedDuration,
    droppedFolder,
    droppedHidden,
    droppedDuplicate,
    droppedUnreadable,
    kept,
).joinToString(",")

fun decodeScanReport(raw: String?): ScanReport? {
    val parts = raw?.split(',')?.map { it.toLongOrNull() } ?: return null
    if (parts.size != 8 || parts.any { it == null }) return null
    val values = parts.map { it!!.toInt() }
    return ScanReport(
        scannedAtEpochMs = parts[0]!!,
        rowsSeen = values[1],
        droppedDuration = values[2],
        droppedFolder = values[3],
        droppedHidden = values[4],
        droppedDuplicate = values[5],
        droppedUnreadable = values[6],
        kept = values[7],
    )
}

/** Full library rescan. The caller performs the scan for [SyncReason.UserRefresh]. */
class RescanLibrary(
    private val sync: suspend (SyncReason) -> SyncReport,
) {
    suspend fun rescan(): SyncReport = sync(SyncReason.UserRefresh)
}

fun <T> dedupeVolumeRows(rows: List<T>, key: (T) -> String): List<T> {
    val seen = LinkedHashMap<String, T>()
    rows.forEach { row -> seen.putIfAbsent(key(row), row) }
    return seen.values.toList()
}
