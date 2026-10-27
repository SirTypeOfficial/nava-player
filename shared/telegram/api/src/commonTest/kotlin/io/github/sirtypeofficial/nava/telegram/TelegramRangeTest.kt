// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

class TelegramRangeTest {
    @Test
    fun waitsUntilTheFileCoversTheOffset() = runTest {
        val wait = TelegramByteRead(clock = { testScheduler.currentTime })
        val got = wait.await(
            flow {
                emit(FileGrowth("song", fileLength = 1_000, completed = false, totalBytes = 5_000))
                emit(FileGrowth("song", fileLength = 1_016, completed = false, totalBytes = 5_000))
            },
            position = 1_000,
            minimum = 16,
        )
        assertEquals(1_016, got.fileLength)
        assertEquals("song", got.path)
    }

    @Test
    fun timesOutWhenTheRangeStalls() = runTest {
        val wait = TelegramByteRead(timeoutMs = 8_000, clock = { testScheduler.currentTime })
        assertFailsWith<TelegramRangeTimeout> {
            wait.await(
                flow {
                    emit(FileGrowth("song", fileLength = 10, completed = false, totalBytes = 100))
                    delay(60_000)
                },
                position = 50,
                minimum = 10,
            )
        }
    }

    @Test
    fun requestUsesHighPriorityAtTheOffset() = runTest {
        val requests = mutableListOf<TelegramDownloadRequest>()
        val opener = TelegramFileOpen(download = { fileId, priority, offset, limit ->
            requests += TelegramDownloadRequest(fileId, priority, offset, limit)
            flowOf(DownloadProgress(fileId, downloadedBytes = 16, totalBytes = 5_000, localPath = "song", completed = false))
        })
        val growth = opener.prepare(fileId = 9, position = 1_000, limit = 16) { 1_016 }
        assertEquals(TelegramDownloadRequest(9, TELEGRAM_DOWNLOAD_PRIORITY, 1_000, 16), requests.single())
        assertEquals("song", growth.path)
    }

    @Test
    fun completedFileEndsPastTheLastByte() {
        assertEquals(
            RangeStatus.End,
            rangeStatus(fileLength = 100, completed = true, totalBytes = 100, position = 100, minimum = 1),
        )
        assertEquals(
            RangeStatus.Ready,
            rangeStatus(fileLength = 1_016, completed = false, totalBytes = 5_000, position = 1_000, minimum = 16),
        )
    }
}
