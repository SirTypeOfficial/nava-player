// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import io.github.sirtypeofficial.nava.local.AudioCandidateRecord
import io.github.sirtypeofficial.nava.local.TELEGRAM_LIST_PARALLELISM
import io.github.sirtypeofficial.nava.local.TelegramDirEntry
import io.github.sirtypeofficial.nava.local.TelegramDownloadLocations
import io.github.sirtypeofficial.nava.local.TelegramListDecision
import io.github.sirtypeofficial.nava.local.filterTelegramCandidates
import io.github.sirtypeofficial.nava.local.isAllowedTelegramDataPath
import io.github.sirtypeofficial.nava.local.listTelegramTree
import io.github.sirtypeofficial.nava.local.telegramListDecision
import java.io.File
import java.util.concurrent.Executors
import kotlin.collections.distinct
import kotlin.runCatching

/**
 * Walks only canonical paths that stay inside known Telegram download folders.
 * A symlink whose target leaves that folder is not entered and is not returned.
 * At most [TELEGRAM_LIST_PARALLELISM] roots are read at once.
 */
object TelegramDataWalk {
    /** Known Telegram subfolders of forks found on [volumes]; read in the shell process. */
    fun forkRoots(volumes: List<String>): List<String> = forkRootsFrom(volumes) { path -> File(path).list()?.toList() }

    fun list(roots: List<String>, sinceMillis: Long, offset: Int, limit: Int): List<AudioCandidateRecord> =
        page(collect(roots, sinceMillis), offset, limit)

    /** One full walk. The user service caches this and pages it so a scan does not walk again per page. */
    fun collect(roots: List<String>, sinceMillis: Long): List<AudioCandidateRecord> =
        filterTelegramCandidates(walkRoots(roots, sinceMillis), sinceMillis, 0, Int.MAX_VALUE) { path ->
            File(path).canonicalPath
        }

    fun page(found: List<AudioCandidateRecord>, offset: Int, limit: Int): List<AudioCandidateRecord> {
        if (limit <= 0 || offset < 0 || offset >= found.size) return emptyList()
        return found.subList(offset, minOf(found.size, offset + limit)).toList()
    }

    fun openable(path: String): File? {
        val file = runCatching { File(path).canonicalFile }.getOrNull() ?: return null
        if (!file.isFile) return null
        if (!isAllowedTelegramDataPath(file.path)) return null
        return file
    }

    private fun walkRoots(roots: List<String>, sinceMillis: Long): List<AudioCandidateRecord> {
        if (roots.isEmpty()) return emptyList()
        val width = minOf(TELEGRAM_LIST_PARALLELISM, roots.size)
        if (width <= 1) return walkChunk(roots, sinceMillis)
        val pool = Executors.newFixedThreadPool(width)
        return try {
            val chunks = roots.chunked((roots.size + width - 1) / width)
            val tasks = chunks.map { chunk ->
                pool.submit<List<AudioCandidateRecord>> { walkChunk(chunk, sinceMillis) }
            }
            tasks.flatMap { task -> task.get() }
        } finally {
            pool.shutdownNow()
        }
    }

    private fun walkChunk(roots: List<String>, sinceMillis: Long): List<AudioCandidateRecord> =
        listTelegramTree(
            roots = roots,
            children = ::directoryChildren,
            canonical = { path -> File(path).canonicalPath },
            allowed = ::isAllowedTelegramDataPath,
            sinceMillis = sinceMillis,
        )

    private fun directoryChildren(path: String): List<TelegramDirEntry>? {
        val directory = File(path)
        if (!directory.isDirectory) return null
        val files = directory.listFiles() ?: return null
        return files.map { child ->
            val sniff = child.isFile && telegramListDecision(child.name) == TelegramListDecision.Sniff
            TelegramDirEntry(
                name = child.name,
                directory = child.isDirectory,
                sizeBytes = if (child.isFile) child.length() else 0L,
                lastModifiedMs = child.lastModified(),
                head = if (sniff) readHead(child) else ByteArray(0),
            )
        }
    }

    private fun readHead(file: File): ByteArray = runCatching {
        file.inputStream().use { input ->
            val buffer = ByteArray(64)
            val read = input.read(buffer)
            if (read <= 0) ByteArray(0) else buffer.copyOf(read)
        }
    }.getOrDefault(ByteArray(0))
}

/** Known Telegram subfolders of forks found on [volumes]; read in the shell process. */
internal fun forkRootsFrom(volumes: List<String>, list: (String) -> List<String>?): List<String> {
    val subFolders = listOf("Telegram Audio", "Telegram Documents", "Telegram Music", "Telegram Files")
    val knownPackages = TelegramDownloadLocations.clientPackages
    val result = mutableListOf<String>()

    for (volume in volumes) {
        val v = volume.trimEnd('/')
        // Android/data/<pkg>/files/Telegram/<sub>
        val dataRoot = "$v/Android/data"
        runCatching { list(dataRoot) }.getOrNull()?.forEach { pkg ->
            if (pkg in knownPackages) return@forEach
            val telegramDir = "$v/Android/data/$pkg/files/Telegram"
            runCatching { list(telegramDir) }.getOrNull()?.let { subDirs ->
                for (sub in subFolders) {
                    if (subDirs.contains(sub)) {
                        result.add("$telegramDir/$sub")
                    }
                }
            }
        }

        // Android/media/<pkg>/Telegram/<sub>
        val mediaRoot = "$v/Android/media"
        runCatching { list(mediaRoot) }.getOrNull()?.forEach { pkg ->
            if (pkg in knownPackages) return@forEach
            val telegramDir = "$v/Android/media/$pkg/Telegram"
            runCatching { list(telegramDir) }.getOrNull()?.let { subDirs ->
                for (sub in subFolders) {
                    if (subDirs.contains(sub)) {
                        result.add("$telegramDir/$sub")
                    }
                }
            }
        }
    }

    return result.distinct()
}
