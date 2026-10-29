// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.telegram.AuthState
import io.github.sirtypeofficial.nava.telegram.DownloadProgress
import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import io.github.sirtypeofficial.nava.telegram.TelegramChat
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TelegramDownloadGateTest {
    @Test
    fun downloadFileRunsOnlyWhenTheFileIsNotOnDisk() = runBlocking {
        val onDisk = File.createTempFile("nava-local", ".mp3")
        val completed = File.createTempFile("nava-complete", ".mp3")
        try {
            val local = CountingClient(completedPath = null)
            val fromDisk = TelegramDownloadGate(local).resolve(7, onDisk.absolutePath)
            assertTrue(fromDisk is TelegramOpen.Local)
            assertEquals(0, local.downloads)

            val finished = CountingClient(completedPath = completed.absolutePath)
            val fromTdlib = TelegramDownloadGate(finished).resolve(8, null)
            assertTrue(fromTdlib is TelegramOpen.Local)
            assertEquals(0, finished.downloads)

            val missing = CountingClient(completedPath = null)
            val needs = TelegramDownloadGate(missing).resolve(9, "D:/missing/not-here.mp3")
            assertEquals(TelegramOpen.NeedsDownload(9), needs)
            missing.downloadFile(9, 1, 0, 0)
            assertEquals(1, missing.downloads)
        } finally {
            onDisk.delete()
            completed.delete()
        }
    }
}

private class CountingClient(
    private val completedPath: String?,
) : TelegramClient {
    override val authState = MutableStateFlow<AuthState>(AuthState.Ready)
    var downloads: Int = 0

    override suspend fun setCredentials(apiId: Int, apiHash: String) = Unit
    override suspend fun submitPhone(phone: String) = Unit
    override suspend fun submitCode(code: String) = Unit
    override suspend fun submitPassword(password: String) = Unit
    override suspend fun logOut() = Unit
    override suspend fun chats(): List<TelegramChat> = emptyList()
    override suspend fun audioMessages(chatId: Long, fromMessageId: Long, limit: Int): List<TelegramAudio> = emptyList()
    override suspend fun downloadedPrefixSize(fileId: Int, offset: Long): Long = 0
    override suspend fun completedLocalPath(fileId: Int): String? = completedPath

    override fun downloadFile(fileId: Int, priority: Int, offset: Long, limit: Long): Flow<DownloadProgress> {
        downloads += 1
        return flowOf(
            DownloadProgress(
                fileId = fileId,
                downloadedBytes = 0,
                totalBytes = 1,
                localPath = "",
                completed = false,
            ),
        )
    }
}
