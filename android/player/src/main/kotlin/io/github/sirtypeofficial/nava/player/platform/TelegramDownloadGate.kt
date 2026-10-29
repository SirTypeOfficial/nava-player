// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.telegram.TelegramClient
import java.io.File

sealed interface TelegramOpen {
    data class Local(val path: String) : TelegramOpen
    data class NeedsDownload(val fileId: Int) : TelegramOpen
}

/**
 * A file already on disk, or a TDLib file whose download is complete, is played
 * from that path. [TelegramClient.downloadFile] is only for a file that is not here yet.
 */
class TelegramDownloadGate(
    private val client: TelegramClient,
) {
    suspend fun resolve(fileId: Int, onDiskPath: String?): TelegramOpen {
        readableFile(onDiskPath)?.let { return TelegramOpen.Local(it) }
        readableFile(client.completedLocalPath(fileId))?.let { return TelegramOpen.Local(it) }
        return TelegramOpen.NeedsDownload(fileId)
    }
}

internal fun readableFile(path: String?): String? {
    if (path.isNullOrBlank()) return null
    val file = File(path)
    return if (file.isFile && file.canRead()) file.absolutePath else null
}
