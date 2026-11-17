// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.startup

import io.github.sirtypeofficial.nava.local.MusicSource
import io.github.sirtypeofficial.nava.local.ScanProgress
import io.github.sirtypeofficial.nava.local.SourceAvailability
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.local.SyncReport
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.ui.access.MusicSourceScanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ColdStartScanTest {
    @Test
    fun coldStartWaitsUntilTheFirstFrameIsDrawn() = runTest {
        val gate = FirstFrameGate()
        val source = RecordingSource()
        val scanner = MusicSourceScanner(source, awaitColdStart = gate::awaitDrawn)
        val job = launch { scanner.scan(SyncReason.ColdStart) }
        advanceUntilIdle()
        assertEquals(emptyList<SyncReason>(), source.reasons)
        gate.markDrawn()
        advanceUntilIdle()
        job.join()
        assertEquals(listOf(SyncReason.ColdStart), source.reasons)
    }

    @Test
    fun userRefreshDoesNotWaitForTheFirstFrame() = runTest {
        val source = RecordingSource()
        val scanner = MusicSourceScanner(source, awaitColdStart = { error("cold start") })
        val report = scanner.scan(SyncReason.UserRefresh)
        assertEquals(0, report.failed)
        assertEquals(listOf(SyncReason.UserRefresh), source.reasons)
    }
}

private class RecordingSource : MusicSource {
    val reasons = mutableListOf<SyncReason>()
    override val kind: SourceKind = SourceKind.MediaStore
    override val availability = MutableStateFlow(SourceAvailability.Available)
    override val scanProgress = MutableStateFlow<ScanProgress>(ScanProgress.Idle)
    override suspend fun sync(reason: SyncReason): SyncReport {
        reasons += reason
        return SyncReport(0, 0, 0)
    }

    override fun changes(): Flow<Unit> = emptyFlow()
}
