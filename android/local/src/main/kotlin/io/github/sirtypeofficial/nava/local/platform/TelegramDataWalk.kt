// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import io.github.sirtypeofficial.nava.local.AudioCandidateRecord
import io.github.sirtypeofficial.nava.local.filterTelegramCandidates
import io.github.sirtypeofficial.nava.local.isAllowedTelegramDataPath
import java.io.File

/**
 * Walks only canonical paths that stay inside Telegram's private download folders.
 * A symlink whose target leaves that folder is not entered and is not returned.
 */
object TelegramDataWalk {
    fun list(roots: List<String>, sinceMillis: Long, offset: Int, limit: Int): List<AudioCandidateRecord> {
        val found = ArrayList<AudioCandidateRecord>()
        val seen = HashSet<String>()
        for (root in roots) {
            val directory = File(root)
            if (!directory.isDirectory) continue
            walk(directory, sinceMillis, found, seen)
        }
        return filterTelegramCandidates(found, sinceMillis, offset, limit) { path ->
            File(path).canonicalPath
        }
    }

    fun openable(path: String): File? {
        val file = runCatching { File(path).canonicalFile }.getOrNull() ?: return null
        if (!file.isFile) return null
        if (!isAllowedTelegramDataPath(file.path)) return null
        return file
    }

    private fun walk(
        directory: File,
        sinceMillis: Long,
        out: MutableList<AudioCandidateRecord>,
        seen: MutableSet<String>,
    ) {
        val canonical = runCatching { directory.canonicalPath }.getOrNull() ?: return
        if (!isAllowedTelegramDataPath(canonical)) return
        if (!seen.add(canonical)) return
        val children = directory.listFiles() ?: return
        for (child in children) {
            if (child.isDirectory) {
                walk(child, sinceMillis, out, seen)
            } else if (child.isFile) {
                val modified = child.lastModified()
                if (sinceMillis > 0L && modified < sinceMillis) continue
                out += AudioCandidateRecord(child.path, child.length(), modified)
            }
        }
    }
}
