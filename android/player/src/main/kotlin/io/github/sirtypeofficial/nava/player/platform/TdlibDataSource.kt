// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.sirtypeofficial.nava.player.platform

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSourceException
import androidx.media3.datasource.DataSpec
import io.github.sirtypeofficial.nava.telegram.FileGrowth
import io.github.sirtypeofficial.nava.telegram.RangeStatus
import io.github.sirtypeofficial.nava.telegram.TelegramByteRead
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import io.github.sirtypeofficial.nava.telegram.TelegramDownloadFailed
import io.github.sirtypeofficial.nava.telegram.TelegramRangeTimeout
import io.github.sirtypeofficial.nava.telegram.TelegramStream
import io.github.sirtypeofficial.nava.telegram.TELEGRAM_RANGE_TIMEOUT_MS
import io.github.sirtypeofficial.nava.telegram.rangeStatus
import java.io.IOException
import java.io.RandomAccessFile
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.min
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking

@OptIn(UnstableApi::class)
class TdlibDataSource(
    private val client: TelegramClient,
    timeoutMs: Long = TELEGRAM_RANGE_TIMEOUT_MS,
    private val wait: TelegramByteRead = TelegramByteRead(timeoutMs = timeoutMs),
) : BaseDataSource(true) {
    private val session = SupervisorJob()
    private val scope = CoroutineScope(session + Dispatchers.IO)
    private val stream = TelegramStream(
        parent = scope,
        wait = wait,
        prefixAt = { fileId, offset -> client.downloadedPrefixSize(fileId, offset) },
        download = { fileId, priority, offset, limit ->
            client.downloadFile(fileId, priority, offset, limit)
        },
    )
    private var file: RandomAccessFile? = null
    private var sourcePath: String? = null
    private var sourceUri: Uri? = null
    private var fileId: Int = 0
    private var position = 0L
    private var bytesRemaining = 0L
    private var opened = false

    @Volatile
    private var closed = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        fileId = fileIdOf(dataSpec.uri)
        val start = dataSpec.position.coerceAtLeast(0L)
        val requested = dataSpec.length
        val limit = if (requested < 0L) 0L else requested
        val tick = await(fileId, start, 1L, limit)
        val status = rangeStatus(
            tick.downloadOffset,
            tick.downloadedPrefixSize,
            tick.completed,
            tick.totalBytes,
            start,
            1L,
        )
        sourceUri = dataSpec.uri
        position = start
        if (status == RangeStatus.End || tick.path.isEmpty()) {
            bytesRemaining = 0L
            opened = true
            transferStarted(dataSpec)
            return 0L
        }
        useFile(tick.path, start)
        val resolved = when {
            requested >= 0L -> requested
            tick.totalBytes > start -> tick.totalBytes - start
            else -> C.LENGTH_UNSET.toLong()
        }
        bytesRemaining = resolved
        opened = true
        transferStarted(dataSpec)
        return resolved
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val want = if (bytesRemaining < 0L) length else min(length.toLong(), bytesRemaining).toInt()
        if (want == 0) return C.RESULT_END_OF_INPUT
        val tick = await(fileId, position, want.toLong(), 0L)
        val status = rangeStatus(
            tick.downloadOffset,
            tick.downloadedPrefixSize,
            tick.completed,
            tick.totalBytes,
            position,
            want.toLong(),
        )
        if (status == RangeStatus.End) return C.RESULT_END_OF_INPUT
        if (tick.path.isEmpty()) return C.RESULT_END_OF_INPUT
        val current = useFile(tick.path, position)
        val available = (tick.downloadOffset + tick.downloadedPrefixSize - position).coerceAtLeast(0L)
        if (available == 0L) return C.RESULT_END_OF_INPUT
        val read = current.read(buffer, offset, min(want.toLong(), available).toInt())
        if (read < 0) return C.RESULT_END_OF_INPUT
        position += read
        if (bytesRemaining > 0L) bytesRemaining -= read
        bytesTransferred(read)
        return read
    }

    override fun getUri(): Uri? = sourceUri

    override fun close() {
        closed = true
        stream.close()
        session.cancel()
        try {
            file?.close()
        } finally {
            file = null
            sourcePath = null
            if (opened) {
                opened = false
                transferEnded()
            }
        }
    }

    private fun await(id: Int, at: Long, minimum: Long, limit: Long): FileGrowth {
        if (closed) throw cancelled()
        return try {
            runBlocking(stream.job) { stream.awaitReady(id, at, minimum, limit) }
        } catch (timeout: TelegramRangeTimeout) {
            throw DataSourceException(
                timeout.message,
                timeout,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            )
        } catch (failed: TelegramDownloadFailed) {
            throw DataSourceException(
                failed.message,
                failed,
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled()
        }
    }

    private fun useFile(path: String, at: Long): RandomAccessFile {
        val current = file
        if (current != null && sourcePath == path) {
            if (current.filePointer != at) current.seek(at)
            return current
        }
        current?.close()
        val random = RandomAccessFile(path, "r")
        random.seek(at)
        file = random
        sourcePath = path
        return random
    }

    private fun fileIdOf(uri: Uri): Int {
        if (uri.scheme == TELEGRAM_URI_SCHEME) {
            uri.lastPathSegment?.toIntOrNull()?.let { return it }
        }
        throw IOException("telegram file is missing")
    }

    private fun cancelled(): DataSourceException = DataSourceException(
        "Telegram download cancelled",
        null,
        PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
    )
}
