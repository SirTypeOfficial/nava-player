// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

const val TELEGRAM_DOWNLOAD_PRIORITY = 32
const val TELEGRAM_RANGE_TIMEOUT_MS = 8_000L

class TelegramRangeTimeout(
    val position: Long,
    val timeoutMs: Long,
) : Exception("Telegram download timed out after ${timeoutMs}ms at byte $position")

class TelegramDownloadFailed : Exception("Telegram file cannot be downloaded")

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
    val downloadOffset: Long,
    val downloadedPrefixSize: Long,
    val completed: Boolean,
    val totalBytes: Long,
    val failed: Boolean = false,
)

enum class RangeStatus { Pending, Ready, End }

fun DownloadProgress.toGrowth(): FileGrowth = FileGrowth(
    path = localPath,
    downloadOffset = downloadOffset,
    downloadedPrefixSize = downloadedPrefixSize,
    completed = completed,
    totalBytes = totalBytes,
    failed = !canBeDownloaded && !completed,
)

fun mergeGrowth(current: FileGrowth?, next: FileGrowth): FileGrowth {
    if (current == null) return next
    if (next.failed || next.completed) return next.copy(path = next.path.ifEmpty { current.path })
    if (next.downloadOffset == current.downloadOffset && next.downloadedPrefixSize < current.downloadedPrefixSize) {
        return current.copy(
            path = next.path.ifEmpty { current.path },
            totalBytes = if (next.totalBytes > 0L) next.totalBytes else current.totalBytes,
        )
    }
    return next.copy(path = next.path.ifEmpty { current.path })
}

/**
 * Ready when the downloaded prefix covers position P for need N, or the file is complete.
 * The on-disk length is ignored: TDLib preallocates and sparse-writes.
 */
fun rangeStatus(
    downloadOffset: Long,
    downloadedPrefixSize: Long,
    completed: Boolean,
    totalBytes: Long,
    position: Long,
    minimum: Long,
): RangeStatus {
    if (position < 0L) return RangeStatus.Pending
    val prefixEnd = downloadOffset + downloadedPrefixSize.coerceAtLeast(0L)
    if (completed) {
        val end = when {
            totalBytes > 0L -> totalBytes
            prefixEnd > 0L -> prefixEnd
            else -> 0L
        }
        return if (position >= end) RangeStatus.End else RangeStatus.Ready
    }
    if (totalBytes > 0L && position >= totalBytes) return RangeStatus.End
    val remaining = if (totalBytes > position) totalBytes - position else Long.MAX_VALUE
    if (remaining <= 0L) return RangeStatus.End
    val need = minimum.coerceAtLeast(1L).let { asked ->
        if (remaining == Long.MAX_VALUE) asked else asked.coerceAtMost(remaining)
    }
    if (downloadOffset <= position && prefixEnd >= position + need) return RangeStatus.Ready
    return RangeStatus.Pending
}

class TelegramByteRead(
    private val timeoutMs: Long = TELEGRAM_RANGE_TIMEOUT_MS,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    suspend fun await(updates: Flow<FileGrowth>, position: Long, minimum: Long): FileGrowth = coroutineScope {
        val start = clock()
        val deferred = CompletableDeferred<FileGrowth>()
        val collector = launch {
            updates.collect { tick ->
                if (deferred.isCompleted) return@collect
                if (tick.failed) {
                    deferred.completeExceptionally(TelegramDownloadFailed())
                    return@collect
                }
                val status = rangeStatus(
                    tick.downloadOffset,
                    tick.downloadedPrefixSize,
                    tick.completed,
                    tick.totalBytes,
                    position,
                    minimum,
                )
                val readable = status == RangeStatus.End ||
                    (status == RangeStatus.Ready && tick.path.isNotEmpty())
                if (readable) deferred.complete(tick)
            }
            if (!deferred.isCompleted) deferred.completeExceptionally(TelegramRangeTimeout(position, timeoutMs))
        }
        val timer = launch {
            while (!deferred.isCompleted) {
                if (clock() - start > timeoutMs) {
                    deferred.completeExceptionally(TelegramRangeTimeout(position, timeoutMs))
                    break
                }
                delay(50)
            }
        }
        try {
            deferred.await()
        } finally {
            collector.cancel()
            timer.cancel()
        }
    }
}

class TelegramStream(
    parent: CoroutineScope,
    private val wait: TelegramByteRead = TelegramByteRead(),
    private val prefixAt: suspend (fileId: Int, offset: Long) -> Long = { _, _ -> 0L },
    private val download: (fileId: Int, priority: Int, offset: Long, limit: Long) -> Flow<DownloadProgress>,
) {
    val job: Job = SupervisorJob(parent.coroutineContext[Job])
    private val scope = CoroutineScope(parent.coroutineContext + job)
    private val growth = MutableStateFlow<FileGrowth?>(null)
    private var generation = 0
    private var activeFile = 0
    private var activeOffset = Long.MIN_VALUE
    private var downloadJob: Job? = null

    suspend fun awaitReady(fileId: Int, position: Long, minimum: Long, limit: Long): FileGrowth {
        if (!job.isActive) throw CancellationException("Telegram download cancelled")
        ensureDownload(fileId, position, minimum, limit)
        return wait.await(growth.filterNotNull(), position, minimum)
    }

    fun close() {
        job.cancel()
    }

    private fun ensureDownload(fileId: Int, position: Long, minimum: Long, limit: Long) {
        if (!shouldRestart(fileId, position, minimum)) return
        val gen = ++generation
        activeFile = fileId
        activeOffset = position
        downloadJob?.cancel()
        growth.value = null
        val request = telegramDownloadRequest(fileId, position, if (limit > 0L) limit else 0L)
        downloadJob = scope.launch {
            val probed = try {
                prefixAt(fileId, position)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                0L
            }
            if (probed > 0L && gen == generation) {
                growth.value = FileGrowth(
                    path = "",
                    downloadOffset = position,
                    downloadedPrefixSize = probed,
                    completed = false,
                    totalBytes = 0L,
                    failed = false,
                )
            }
            try {
                download(request.fileId, request.priority, request.offset, request.limit).collect { progress ->
                    if (gen != generation) return@collect
                    growth.value = mergeGrowth(growth.value, progress.toGrowth())
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (gen == generation) {
                    growth.value = FileGrowth(
                        path = growth.value?.path.orEmpty(),
                        downloadOffset = position,
                        downloadedPrefixSize = 0L,
                        completed = false,
                        totalBytes = growth.value?.totalBytes ?: 0L,
                        failed = true,
                    )
                }
            }
        }
    }

    private fun shouldRestart(fileId: Int, position: Long, minimum: Long): Boolean {
        val tick = growth.value
        if (tick?.failed == true && activeFile == fileId && activeOffset == position) return false
        if (tick != null && !tick.failed && activeFile == fileId) {
            val status = rangeStatus(
                tick.downloadOffset,
                tick.downloadedPrefixSize,
                tick.completed,
                tick.totalBytes,
                position,
                minimum,
            )
            if (status == RangeStatus.Ready || status == RangeStatus.End) return false
            val prefixEnd = tick.downloadOffset + tick.downloadedPrefixSize
            val onThisPrefix = tick.downloadOffset <= position && position <= prefixEnd
            if (onThisPrefix && downloadJob?.isActive == true && activeOffset <= position) return false
        }
        if (activeFile == fileId && activeOffset == position && downloadJob?.isActive == true) return false
        return true
    }
}

class TelegramFileOpen(
    private val download: (fileId: Int, priority: Int, offset: Long, limit: Long) -> Flow<DownloadProgress>,
    private val wait: TelegramByteRead = TelegramByteRead(),
    private val prefixAt: suspend (fileId: Int, offset: Long) -> Long = { _, _ -> 0L },
) {
    suspend fun prepare(fileId: Int, position: Long, limit: Long): FileGrowth = coroutineScope {
        val stream = TelegramStream(
            parent = this,
            wait = wait,
            prefixAt = prefixAt,
            download = download,
        )
        try {
            stream.awaitReady(fileId, position, minimum = 1L, limit = limit)
        } finally {
            stream.close()
        }
    }
}
