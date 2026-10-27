// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

const val TELEGRAM_DOWNLOAD_PRIORITY = 32
const val TELEGRAM_RANGE_TIMEOUT_MS = 8_000L

class TelegramRangeTimeout : Exception()

data class TelegramDownloadRequest(
    val fileId: Int,
    val priority: Int,
    val offset: Long,
    val limit: Long,
)

fun telegramDownloadRequest(fileId: Int, offset: Long, limit: Long): TelegramDownloadRequest =
    TelegramDownloadRequest(fileId, TELEGRAM_DOWNLOAD_PRIORITY, offset, limit)

data class FileGrowth(
    val path: String,
    val fileLength: Long,
    val completed: Boolean,
    val totalBytes: Long,
)

enum class RangeStatus { Pending, Ready, End }

fun rangeStatus(
    fileLength: Long,
    completed: Boolean,
    totalBytes: Long,
    position: Long,
    minimum: Long,
): RangeStatus {
    if (position < 0L) return RangeStatus.Pending
    if (completed && totalBytes > 0L && position >= totalBytes) return RangeStatus.End
    if (completed && fileLength <= position) return RangeStatus.End
    val need = position + minimum.coerceAtLeast(1L)
    if (fileLength >= need) return RangeStatus.Ready
    if (completed && fileLength > position) return RangeStatus.Ready
    return RangeStatus.Pending
}

class TelegramByteRead(
    private val timeoutMs: Long = TELEGRAM_RANGE_TIMEOUT_MS,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    suspend fun await(updates: Flow<FileGrowth>, position: Long, minimum: Long): FileGrowth = coroutineScope {
        val start = clock()
        val deferred = CompletableDeferred<FileGrowth>()
        launch {
            updates.collect { tick ->
                val status = rangeStatus(tick.fileLength, tick.completed, tick.totalBytes, position, minimum)
                if (status != RangeStatus.Pending && !deferred.isCompleted) deferred.complete(tick)
            }
            if (!deferred.isCompleted) deferred.completeExceptionally(TelegramRangeTimeout())
        }
        launch {
            while (!deferred.isCompleted) {
                if (clock() - start > timeoutMs) {
                    deferred.completeExceptionally(TelegramRangeTimeout())
                    break
                }
                delay(50)
            }
        }
        deferred.await()
    }
}

class TelegramFileOpen(
    private val download: (fileId: Int, priority: Int, offset: Long, limit: Long) -> Flow<DownloadProgress>,
    private val wait: TelegramByteRead = TelegramByteRead(),
) {
    suspend fun prepare(
        fileId: Int,
        position: Long,
        limit: Long,
        fileLength: (String) -> Long,
    ): FileGrowth {
        val request = telegramDownloadRequest(fileId, position, limit)
        val updates = download(request.fileId, request.priority, request.offset, request.limit).mapToGrowth(fileLength)
        return wait.await(updates, position, minimum = 1L)
    }
}

private fun Flow<DownloadProgress>.mapToGrowth(fileLength: (String) -> Long): Flow<FileGrowth> =
    kotlinx.coroutines.flow.flow {
        collect { progress ->
            emit(
                FileGrowth(
                    path = progress.localPath,
                    fileLength = if (progress.localPath.isEmpty()) 0L else fileLength(progress.localPath),
                    completed = progress.completed,
                    totalBytes = progress.totalBytes,
                ),
            )
        }
    }
