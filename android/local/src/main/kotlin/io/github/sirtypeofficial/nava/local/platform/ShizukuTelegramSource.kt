// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.os.DeadObjectException
import android.os.ParcelFileDescriptor
import io.github.sirtypeofficial.nava.local.FileEntry
import io.github.sirtypeofficial.nava.local.TelegramDownloadLocations
import io.github.sirtypeofficial.nava.local.isAllowedTelegramDataPath
import io.github.sirtypeofficial.nava.local.pathFromShizukuPlaybackUri
import io.github.sirtypeofficial.nava.local.relativeTelegramPath
import io.github.sirtypeofficial.nava.local.shizukuPlaybackUri
import io.github.sirtypeofficial.nava.local.telegramDataRoots

class ShizukuTelegramSource(
    private val bridge: TelegramAudioBridge,
    private val roots: List<String> = telegramDataRoots(),
    private val pageSize: Int = PAGE,
) : ExternalAudioSource {
    override val sourceId: String = TelegramDownloadLocations.SHIZUKU_SOURCE_ID

    override fun listFiles(sinceEpochMs: Long): Sequence<FileEntry> = sequence {
        if (!bridge.alive) throw DeadObjectException()
        var offset = 0
        while (offset < MAX_OFFSET) {
            val page = bridge.list(roots, sinceEpochMs, offset, pageSize)
            for (item in page) {
                if (!isAllowedTelegramDataPath(item.path)) continue
                val name = item.path.substringAfterLast('/')
                yield(
                    FileEntry(
                        sourceId = sourceId,
                        documentId = item.path,
                        documentUri = shizukuPlaybackUri(item.path),
                        displayName = name,
                        relativePath = relativeTelegramPath(item.path),
                        sizeBytes = item.sizeBytes,
                        lastModifiedMs = item.lastModifiedMs,
                        mimeType = null,
                    ),
                )
            }
            if (page.size < pageSize) break
            offset += page.size
        }
    }

    override fun open(entry: FileEntry): ParcelFileDescriptor {
        if (!bridge.alive) throw DeadObjectException()
        val path = pathFromShizukuPlaybackUri(entry.documentUri) ?: entry.documentId
        return bridge.open(path)
    }

    private companion object {
        const val PAGE: Int = 200
        const val MAX_OFFSET: Int = 1_000_000
    }
}
