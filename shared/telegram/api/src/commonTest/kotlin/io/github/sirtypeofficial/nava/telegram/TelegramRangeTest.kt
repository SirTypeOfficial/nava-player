// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class TelegramRangeTest {
    @Test
    fun waitsUntilThePrefixCoversTheOffset() = runTest {
        val wait = TelegramByteRead(clock = { testScheduler.currentTime })
        val got = wait.await(
            flow {
                emit(growth(prefix = 1_000))
                emit(growth(prefix = 1_016))
            },
            position = 1_000,
            minimum = 16,
        )
        assertEquals(1_016, got.downloadedPrefixSize)
        assertEquals("song", got.path)
    }

    @Test
    fun sparseFileStaysPendingWhenThePrefixIsShort() {
        assertEquals(
            RangeStatus.Ready,
            rangeStatus(
                downloadOffset = 0,
                downloadedPrefixSize = 100,
                completed = false,
                totalBytes = 5_000_000,
                position = 0,
                minimum = 16,
            ),
        )
        assertEquals(
            RangeStatus.Pending,
            rangeStatus(
                downloadOffset = 0,
                downloadedPrefixSize = 100,
                completed = false,
                totalBytes = 5_000_000,
                position = 1_000,
                minimum = 16,
            ),
        )
    }

    @Test
    fun timesOutWhenTheRangeStalls() = runTest {
        val wait = TelegramByteRead(timeoutMs = 8_000, clock = { testScheduler.currentTime })
        val error = assertFailsWith<TelegramRangeTimeout> {
            wait.await(
                flow {
                    emit(growth(prefix = 10, total = 100))
                    delay(60_000)
                },
                position = 50,
                minimum = 10,
            )
        }
        assertEquals(50L, error.position)
        assertTrue(error.message!!.contains("timed out"))
    }

    @Test
    fun failedDownloadIsAnError() = runTest {
        val wait = TelegramByteRead(clock = { testScheduler.currentTime })
        assertFailsWith<TelegramDownloadFailed> {
            wait.await(flowOf(growth(prefix = 0, failed = true)), position = 0, minimum = 1)
        }
    }

    @Test
    fun requestUsesHighPriorityAtTheOffset() = runTest {
        val requests = mutableListOf<TelegramDownloadRequest>()
        val opener = TelegramFileOpen(download = { fileId, priority, offset, limit ->
            requests += TelegramDownloadRequest(fileId, priority, offset, limit)
            flowOf(
                DownloadProgress(
                    fileId = fileId,
                    downloadedBytes = 16,
                    totalBytes = 5_000,
                    localPath = "song",
                    completed = false,
                    downloadOffset = offset,
                    downloadedPrefixSize = 16,
                ),
            )
        })
        val ready = opener.prepare(fileId = 9, position = 1_000, limit = 16)
        assertEquals(TelegramDownloadRequest(9, TELEGRAM_DOWNLOAD_PRIORITY, 1_000, 16), requests.single())
        assertEquals("song", ready.path)
    }

    @Test
    fun seekOutsideThePrefixRequestsThatOffset() = runTest {
        val requests = mutableListOf<Long>()
        val stream = TelegramStream(
            parent = backgroundScope,
            wait = TelegramByteRead(timeoutMs = 30_000, clock = { testScheduler.currentTime }),
            download = { fileId, _, offset, _ ->
                requests += offset
                flowOf(
                    DownloadProgress(
                        fileId = fileId,
                        downloadedBytes = 32,
                        totalBytes = 5_000_000,
                        localPath = "song",
                        completed = false,
                        downloadOffset = offset,
                        downloadedPrefixSize = if (offset == 0L) 100L else 32L,
                    ),
                )
            },
        )
        val first = stream.awaitReady(fileId = 9, position = 0L, minimum = 16L, limit = 0L)
        assertEquals(listOf(0L), requests)
        assertEquals(100L, first.downloadedPrefixSize)
        val inside = stream.awaitReady(fileId = 9, position = 50L, minimum = 16L, limit = 0L)
        assertEquals(listOf(0L), requests)
        assertEquals(100L, inside.downloadedPrefixSize)
        val seek = stream.awaitReady(fileId = 9, position = 50_000L, minimum = 16L, limit = 0L)
        assertEquals(listOf(0L, 50_000L), requests)
        assertEquals(50_000L, seek.downloadOffset)
        stream.close()
    }

    @Test
    fun closingTheStreamCancelsTheWait() = runTest {
        val stream = TelegramStream(
            parent = backgroundScope,
            wait = TelegramByteRead(timeoutMs = 120_000, clock = { testScheduler.currentTime }),
            download = { _, _, _, _ ->
                flow { delay(120_000) }
            },
        )
        val waiter = launch(stream.job) {
            stream.awaitReady(fileId = 1, position = 0L, minimum = 1L, limit = 0L)
        }
        testScheduler.runCurrent()
        assertTrue(waiter.isActive)
        stream.close()
        testScheduler.advanceUntilIdle()
        assertTrue(waiter.isCancelled)
    }

    @Test
    fun completedFileEndsPastTheLastByte() {
        assertEquals(
            RangeStatus.End,
            rangeStatus(
                downloadOffset = 0,
                downloadedPrefixSize = 100,
                completed = true,
                totalBytes = 100,
                position = 100,
                minimum = 1,
            ),
        )
        assertEquals(
            RangeStatus.Ready,
            rangeStatus(
                downloadOffset = 0,
                downloadedPrefixSize = 1_016,
                completed = false,
                totalBytes = 5_000,
                position = 1_000,
                minimum = 16,
            ),
        )
    }
}

private fun growth(
    prefix: Long,
    total: Long = 5_000,
    failed: Boolean = false,
) = FileGrowth(
    path = "song",
    downloadOffset = 0,
    downloadedPrefixSize = prefix,
    completed = false,
    totalBytes = total,
    failed = failed,
)
