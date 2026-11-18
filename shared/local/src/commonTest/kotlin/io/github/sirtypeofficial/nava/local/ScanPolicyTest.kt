// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class ScanPolicyTest {
    @Test
    fun volumesIncludeEveryReportedNameAndTheMergedExternalVolume() {
        val volumes = volumesToQuery(35, setOf("external_primary", "1a2b-3c4d", "internal", " "))
        assertEquals(listOf("1a2b-3c4d", "external_primary", VOLUME_EXTERNAL), volumes)
        assertEquals(listOf(VOLUME_EXTERNAL), volumesToQuery(35, emptySet()))
        assertEquals(listOf(VOLUME_EXTERNAL), volumesToQuery(28, setOf("external_primary")))
        assertFalse(volumesToQuery(35, setOf("external_primary")).let { it.size == 1 && it.single() == "external_primary" })
    }

    @Test
    fun selectionDropsPendingAndTrashedAndDoesNotFilterDuration() {
        val selection = mediaStoreAudioSelection("is_pending", "is_trashed")
        assertEquals("(is_pending = 0 OR is_pending IS NULL) AND (is_trashed = 0 OR is_trashed IS NULL)", selection)
        assertTrue(selection!!.contains("is_pending"))
        assertFalse(selection.contains("duration", ignoreCase = true))
        assertNull(mediaStoreAudioSelection(null, null))
    }

    @Test
    fun audioIncludesMusicAudiobooksAndAudioMime() {
        assertTrue(isScannableAudio(isMusic = 1, isAudiobook = 0, mime = "audio/mpeg"))
        assertTrue(isScannableAudio(isMusic = 0, isAudiobook = 1, mime = null))
        assertTrue(isScannableAudio(isMusic = 0, isAudiobook = 0, mime = "audio/ogg"))
        assertFalse(isScannableAudio(isMusic = 0, isAudiobook = 0, mime = "image/jpeg"))
        assertFalse(isScannableAudio(isMusic = 0, isAudiobook = 0, mime = null))
    }

    @Test
    fun unknownDurationIsKeptAndEachDropStageIsCounted() {
        assertEquals(
            RowFate.Kept,
            fateOf(0, minDurationMs = 30_000, folderAccepted = true, hidden = false, duplicate = false, readable = true),
        )
        assertEquals(
            RowFate.Duration,
            fateOf(10_000, minDurationMs = 30_000, folderAccepted = true, hidden = false, duplicate = false, readable = true),
        )
        val report = tallyScan(
            listOf(RowFate.Kept, RowFate.Duration, RowFate.Folder, RowFate.Hidden, RowFate.Duplicate, RowFate.Unreadable),
            scannedAtEpochMs = 99,
        )
        assertEquals(6, report.rowsSeen)
        assertEquals(1, report.droppedDuration)
        assertEquals(1, report.droppedFolder)
        assertEquals(1, report.droppedHidden)
        assertEquals(1, report.droppedDuplicate)
        assertEquals(1, report.droppedUnreadable)
        assertEquals(1, report.kept)
        assertEquals(report, decodeScanReport(report.encode()))
        assertNull(decodeScanReport("1,2"))
    }

    @Test
    fun emptyLibraryDoesNotSkipAMatchingGeneration() {
        assertFalse(skipGenerationMatch(storedCopies = 0, needsTags = false))
        assertTrue(skipGenerationMatch(storedCopies = 3, needsTags = false))
        assertFalse(skipGenerationMatch(storedCopies = 3, needsTags = true))
    }

    @Test
    fun failedHashDoesNotForceAnotherFullScan() {
        assertTrue(skipGenerationMatch(storedCopies = 3, needsTags = false))
    }

    @Test
    fun rescanAsksForAUserRefresh() = runBlocking {
        val reasons = mutableListOf<SyncReason>()
        val useCase = RescanLibrary { reason ->
            reasons += reason
            SyncReport(upserted = 4, removed = 0, failed = 0, kept = 4)
        }
        val report = useCase.rescan()
        assertEquals(listOf(SyncReason.UserRefresh), reasons)
        assertEquals(4, report.kept)
    }

    @Test
    fun theSameFileFromTwoVolumesIsOneRow() {
        val rows = dedupeVolumeRows(listOf("a", "a", "b")) { it }
        assertEquals(listOf("a", "b"), rows)
    }

    @Test
    fun commitPageSizesGrowsAndCapsAtMax() {
        assertEquals(listOf(150, 300, 600, 1200, 2000, 750), commitPageSizes(5000))
        assertEquals(listOf(100), commitPageSizes(100))
        assertEquals(emptyList<Int>(), commitPageSizes(0))
        assertEquals(listOf(3, 4, 3), commitPageSizes(10, first = 3, max = 4))
    }

    @Test
    fun commitPageSizesSumEqualsTotal() {
        listOf(1, 149, 150, 151, 4999, 5000, 12345).forEach { n ->
            assertEquals(n, commitPageSizes(n).sum())
        }
    }
}
