// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import io.github.sirtypeofficial.nava.database.LibraryMetaKeys
import io.github.sirtypeofficial.nava.local.ScanReport
import io.github.sirtypeofficial.nava.local.encode
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.runVmTest
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScanReportViewModelTest {
    @Test
    fun loadsTheStoredStageCounts() = runVmTest {
        val repository = FakeLibraryRepository()
        repository.meta[LibraryMetaKeys.LAST_SCAN_REPORT] = ScanReport(
            scannedAtEpochMs = 1_700_000_000_000,
            rowsSeen = 9,
            droppedDuration = 2,
            droppedFolder = 1,
            droppedHidden = 1,
            droppedDuplicate = 1,
            droppedUnreadable = 1,
            kept = 3,
        ).encode()
        val viewModel = ScanReportViewModel(repository, StandardTestDispatcher(testScheduler))
        advanceUntilIdle()
        val report = viewModel.report.value
        assertEquals(9, report?.rowsSeen)
        assertEquals(2, report?.droppedDuration)
        assertEquals(1, report?.droppedFolder)
        assertEquals(1, report?.droppedHidden)
        assertEquals(1, report?.droppedDuplicate)
        assertEquals(1, report?.droppedUnreadable)
        assertEquals(3, report?.kept)
    }

    @Test
    fun missingReportStaysEmpty() = runVmTest {
        val viewModel = ScanReportViewModel(FakeLibraryRepository(), StandardTestDispatcher(testScheduler))
        advanceUntilIdle()
        assertNull(viewModel.report.value)
    }
}
