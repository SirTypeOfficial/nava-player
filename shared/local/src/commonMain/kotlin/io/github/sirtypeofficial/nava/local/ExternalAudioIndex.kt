// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

/**
 * One file from a pluggable lister (SAF today, Shizuku later).
 * [documentUri] is the playback URI. [documentId] is the stable id inside that source.
 */
data class FileEntry(
    val sourceId: String,
    val documentId: String,
    val documentUri: String,
    val displayName: String,
    val relativePath: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val mimeType: String?,
)

data class ExternalFingerprint(
    val documentUri: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
)

data class IndexPartition(
    val read: List<FileEntry>,
    val unchanged: List<FileEntry>,
)

data class DocumentChild(
    val documentId: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long = 0,
    val lastModifiedMs: Long = 0,
)

const val DOCUMENT_DIRECTORY: String = "vnd.android.document/directory"

enum class TelegramGrantKind { SavedMusic, OtherApps }

fun isDocumentDirectory(mimeType: String): Boolean {
    val mime = mimeType.trim()
    return mime.equals(DOCUMENT_DIRECTORY, ignoreCase = true) || mime.endsWith("/directory", ignoreCase = true)
}

/** Depth-first listing of files. Directories are not yielded. Cycles are ignored. */
fun walkDocumentTree(
    rootId: String,
    childrenOf: (String) -> List<DocumentChild>,
): Sequence<DocumentChild> = sequence {
    val stack = ArrayDeque<String>()
    val seen = HashSet<String>()
    stack.add(rootId)
    while (stack.isNotEmpty()) {
        val parent = stack.removeFirst()
        if (!seen.add(parent)) continue
        for (child in childrenOf(parent)) {
            if (isDocumentDirectory(child.mimeType)) stack.add(child.documentId)
            else yield(child)
        }
    }
}

fun partitionExternalFiles(
    files: List<FileEntry>,
    known: Map<String, ExternalFingerprint>,
): IndexPartition {
    val read = ArrayList<FileEntry>()
    val unchanged = ArrayList<FileEntry>()
    for (file in files) {
        val prior = known[file.documentUri]
        if (
            prior != null &&
            prior.sizeBytes == file.sizeBytes &&
            prior.lastModifiedMs == file.lastModifiedMs
        ) {
            unchanged.add(file)
        } else {
            read.add(file)
        }
    }
    return IndexPartition(read, unchanged)
}

fun shouldKeepExternalAudio(mimeType: String?, head: ByteArray, durationMs: Long, minDurationMs: Long): Boolean {
    if (!isAudioPayload(mimeType, head)) return false
    if (durationMs > 0L && minDurationMs > 0L && durationMs < minDurationMs) return false
    return true
}

/**
 * Which Settings card a persisted tree belongs to.
 * A revoked grant is an empty or unrelated set, so the card asks again.
 */
fun telegramGrantKind(treeUriOrDocumentId: String): TelegramGrantKind? {
    val lower = treeUriOrDocumentId.trim().lowercase()
    if (lower.isEmpty()) return null
    if (lower.contains("android/data") || lower.contains("android%2fdata")) return null
    val media = lower.contains("android/media") || lower.contains("android%2fmedia")
    val telegram = lower.contains("/telegram") || lower.contains("%2ftelegram") || lower.contains(":telegram")
    if (media) return if (telegram) TelegramGrantKind.OtherApps else null
    if (
        lower.contains("music/telegram") ||
        lower.contains("music%2ftelegram") ||
        lower.contains("download/telegram") ||
        lower.contains("download%2ftelegram") ||
        lower.contains("downloads/telegram") ||
        lower.contains("downloads%2ftelegram")
    ) {
        return TelegramGrantKind.SavedMusic
    }
    if (telegram) return TelegramGrantKind.SavedMusic
    return null
}

fun showsTelegramGrant(persisted: Collection<String>, kind: TelegramGrantKind): Boolean =
    persisted.none { telegramGrantKind(it) == kind }
