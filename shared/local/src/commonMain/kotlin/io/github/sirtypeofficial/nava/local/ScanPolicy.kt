// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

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

/**
 * A generation match skips the scan only when the library already has copies and
 * every file has been through the tag pass. A hash that failed stays null and must
 * not schedule another full scan: that loop never finishes on a large library.
 */
fun skipGenerationMatch(storedCopies: Int, needsTags: Boolean): Boolean =
    storedCopies > 0 && !needsTags

/** Rows written to the database before tag and hash IO starts. */
const val SCAN_COMMIT_PAGE: Int = 150

/** Largest page once the first rows are on screen. */
const val SCAN_COMMIT_PAGE_MAX: Int = 2000

/**
 * Page sizes for [total] rows: [first], then doubling, capped at [max]. The first page stays small so
 * songs show fast; later pages are large so open screens re-query the library a few times, not dozens.
 */
fun commitPageSizes(total: Int, first: Int = SCAN_COMMIT_PAGE, max: Int = SCAN_COMMIT_PAGE_MAX): List<Int> {
    if (total <= 0) return emptyList()
    val sizes = mutableListOf<Int>()
    var next = first.coerceAtLeast(1)
    val cap = max.coerceAtLeast(next)
    var left = total
    while (left > 0) {
        val take = minOf(next, left)
        sizes += take
        left -= take
        next = minOf(next * 2, cap)
    }
    return sizes
}

/** Simultaneous file reads while tags and hashes catch up. */
const val TAG_READ_PARALLELISM: Int = 4

/**
 * Same path, size, and modified time. An empty stored path is not a change:
 * older rows did not keep one, and treating that as a change re-reads every file.
 */
fun fingerprintUnchanged(
    storedPath: String,
    storedSize: Long?,
    storedMtime: Long,
    path: String,
    sizeBytes: Long,
    mtimeEpochMs: Long,
): Boolean {
    if (storedSize != sizeBytes || storedMtime != mtimeEpochMs) return false
    if (storedPath.isNotEmpty() && storedPath != path) return false
    return true
}

data class TagCandidate(
    val id: Long,
    val path: String,
    val sizeBytes: Long,
    val mtimeEpochMs: Long,
    val tagged: Boolean,
)

/** Files whose path, size, or mtime changed, and files that have not been tagged yet. */
fun tagReadsNeeded(known: Map<Long, TagCandidate>, incoming: List<TagCandidate>): List<Long> =
    incoming.mapNotNull { row ->
        val previous = known[row.id] ?: return@mapNotNull row.id
        val same = fingerprintUnchanged(
            previous.path,
            previous.sizeBytes,
            previous.mtimeEpochMs,
            row.path,
            row.sizeBytes,
            row.mtimeEpochMs,
        )
        if (same && previous.tagged) null else row.id
    }

/**
 * Writes [rows] in pages. Each page is committed before the next page is required,
 * so a collector can see the first page while later pages are still pending.
 * Cancelling the coroutine stops the following pages and keeps the pages already committed.
 * Pages grow from [pageSize] up to [SCAN_COMMIT_PAGE_MAX].
 */
suspend fun <T> commitPages(
    rows: List<T>,
    pageSize: Int = SCAN_COMMIT_PAGE,
    commit: suspend (page: List<T>, committed: Int, total: Int) -> Unit,
) {
    if (rows.isEmpty()) return
    var committed = 0
    commitPageSizes(rows.size, first = pageSize.coerceAtLeast(1)).forEach { size ->
        coroutineContext.ensureActive()
        val page = rows.subList(committed, committed + size)
        committed += size
        commit(page, committed, rows.size)
    }
}

/**
 * Observer pulses that arrive during one scan collapse into a single follow-up.
 * That follow-up does not queue itself. [pulses] of 0 is one scan; any positive
 * count is two scans, not one scan per pulse.
 */
fun scansForObserverPulses(pulses: Int): Int = if (pulses > 0) 2 else 1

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

/** Duplicate clusters only need a rebuild when the scan changed something, or the user asked for it. */
fun shouldRebuildDuplicates(forced: Boolean, upserted: Int, removed: Int, enriched: Int, dropped: Int): Boolean =
    forced || upserted > 0 || removed > 0 || enriched > 0 || dropped > 0

/** Change key for audio rows only, so a new screenshot or download does not force a full music rescan. */
fun audioGenerationKey(count: Int, maxGenerationModified: Long): String =
    "audio:${count.coerceAtLeast(0)}:${maxGenerationModified.coerceAtLeast(0L)}"
