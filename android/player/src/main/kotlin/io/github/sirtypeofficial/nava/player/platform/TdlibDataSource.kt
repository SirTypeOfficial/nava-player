// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSpec
import io.github.sirtypeofficial.nava.telegram.FileGrowth
import io.github.sirtypeofficial.nava.telegram.RangeStatus
import io.github.sirtypeofficial.nava.telegram.TelegramByteRead
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import io.github.sirtypeofficial.nava.telegram.TelegramRangeTimeout
import io.github.sirtypeofficial.nava.telegram.rangeStatus
import io.github.sirtypeofficial.nava.telegram.telegramDownloadRequest
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import kotlin.math.min
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

@OptIn(UnstableApi::class)
class TdlibDataSource(
    private val client: TelegramClient,
    private val wait: TelegramByteRead = TelegramByteRead(),
) : BaseDataSource(true) {
    private val session = SupervisorJob()
    private val scope = CoroutineScope(session + Dispatchers.IO)
    private val growth = MutableStateFlow<FileGrowth?>(null)
    private var file: RandomAccessFile? = null
    private var sourceUri: Uri? = null
    private var position = 0L
    private var bytesRemaining = 0L
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        val fileId = fileIdOf(dataSpec.uri)
        val start = dataSpec.position.coerceAtLeast(0L)
        val requested = dataSpec.length
        val limit = if (requested < 0L) 0L else requested
        val request = telegramDownloadRequest(fileId, start, limit)
        scope.launch {
            client.downloadFile(request.fileId, request.priority, request.offset, request.limit).collect { progress ->
                val path = progress.localPath
                val length = if (path.isEmpty()) 0L else runCatching { File(path).length() }.getOrDefault(0L)
                growth.value = FileGrowth(path, length, progress.completed, progress.totalBytes)
            }
        }
        val tick = awaitGrowth(start, 1L)
        val status = rangeStatus(tick.fileLength, tick.completed, tick.totalBytes, start, 1L)
        sourceUri = dataSpec.uri
        position = start
        if (status == RangeStatus.End || tick.path.isEmpty()) {
            bytesRemaining = 0L
            opened = true
            transferStarted(dataSpec)
            return 0L
        }
        val random = RandomAccessFile(tick.path, "r")
        random.seek(start)
        file = random
        val resolved = when {
            requested >= 0L -> requested
            tick.totalBytes > start -> tick.totalBytes - start
            tick.fileLength > start -> tick.fileLength - start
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
        val tick = awaitGrowth(position, want.toLong())
        val status = rangeStatus(tick.fileLength, tick.completed, tick.totalBytes, position, want.toLong())
        if (status == RangeStatus.End) return C.RESULT_END_OF_INPUT
        val current = file ?: return C.RESULT_END_OF_INPUT
        val available = (tick.fileLength - position).coerceAtLeast(0L).toInt()
        if (available == 0) return C.RESULT_END_OF_INPUT
        val read = current.read(buffer, offset, min(want, available))
        if (read < 0) return C.RESULT_END_OF_INPUT
        position += read
        if (bytesRemaining > 0L) bytesRemaining -= read
        bytesTransferred(read)
        return read
    }

    override fun getUri(): Uri? = sourceUri

    override fun close() {
        session.cancel()
        try {
            file?.close()
        } finally {
            file = null
            if (opened) {
                opened = false
                transferEnded()
            }
        }
    }

    private fun awaitGrowth(at: Long, minimum: Long): FileGrowth = try {
        runBlocking(session) { wait.await(growth.filterNotNull(), at, minimum) }
    } catch (timeout: TelegramRangeTimeout) {
        throw IOException("telegram range timed out", timeout)
    }

    private fun fileIdOf(uri: Uri): Int {
        if (uri.scheme == TELEGRAM_URI_SCHEME) {
            uri.lastPathSegment?.toIntOrNull()?.let { return it }
        }
        throw IOException("telegram file is missing")
    }
}
