// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

enum class TelegramListDecision { Take, Sniff, Skip }

data class TelegramDirEntry(
    val name: String,
    val directory: Boolean,
    val sizeBytes: Long = 0L,
    val lastModifiedMs: Long = 0L,
    val head: ByteArray = ByteArray(0),
)

const val TELEGRAM_LIST_MAX_FILES: Int = 40_000
const val TELEGRAM_LIST_MAX_DEPTH: Int = 16
const val TELEGRAM_LIST_PARALLELISM: Int = 4

private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "ogg", "opus", "flac", "wav", "wma")
private val VOLUME_UUID = Regex("""[0-9a-fA-F]{4}-[0-9a-fA-F]{4}""")

/** Known audio names are listed as-is. `.mp4` and extension-less files need a header sniff. */
fun telegramListDecision(fileName: String): TelegramListDecision {
    val base = fileName.substringAfterLast('/').substringAfterLast('\\')
    val dot = base.lastIndexOf('.')
    if (dot <= 0 || dot == base.lastIndex) return TelegramListDecision.Sniff
    val ext = base.substring(dot + 1).lowercase()
    if (ext == "mp4") return TelegramListDecision.Sniff
    if (ext in AUDIO_EXTENSIONS) return TelegramListDecision.Take
    return TelegramListDecision.Skip
}

fun defaultEmulatedVolumes(): List<String> =
    intArrayOf(0, 10, 11, 95, 999).map { user -> "/storage/emulated/$user" }

/** Relative directories under one storage volume. Missing ones are skipped by the walker. */
fun telegramRelativeSuffixes(): List<String> {
    val suffixes = ArrayList<String>()
    for (pkg in TelegramDownloadLocations.clientPackages) {
        suffixes += "Android/media/$pkg/Telegram"
        suffixes += "Android/data/$pkg/files/Telegram"
        suffixes += "Android/data/$pkg/cache"
    }
    suffixes += "Music/Telegram"
    suffixes += "Download/Telegram"
    suffixes += "Download/Telegram Desktop"
    suffixes += "Downloads/Telegram"
    suffixes += "Downloads/Telegram Desktop"
    suffixes += "Telegram"
    return suffixes
}

fun telegramAbsoluteRoots(volumeRoots: List<String>): List<String> =
    volumeRoots.flatMap { volume ->
        val root = volume.trimEnd('/')
        telegramRelativeSuffixes().map { suffix -> "$root/$suffix" }
    }

fun volumeRootsFromStorageNames(names: List<String>): List<String> {
    val roots = ArrayList<String>()
    for (name in names) {
        val clean = name.trim()
        if (clean.isEmpty() || clean == "." || clean == ".." || clean.equals("self", ignoreCase = true)) continue
        if (clean.equals("emulated", ignoreCase = true)) {
            roots += defaultEmulatedVolumes()
        } else if (VOLUME_UUID.matches(clean)) {
            roots += "/storage/$clean"
            roots += "/mnt/media_rw/$clean"
        }
    }
    return roots.distinct()
}

/** Requested roots plus every known tree on volumes the shell can see. */
fun mergeTelegramRoots(requested: List<String>, storageNames: List<String>): List<String> {
    val volumes = volumeRootsFromStorageNames(storageNames).ifEmpty { defaultEmulatedVolumes() }
    val discovered = telegramAbsoluteRoots(volumes)
    return (requested + discovered)
        .map { it.replace('\\', '/').trimEnd('/') }
        .filter { it.isNotEmpty() }
        .distinct()
}

/**
 * Depth-first audio listing. [children] returns null when the directory cannot be read.
 * Cycles, `..`, and paths [allowed] rejects are not entered. Stops at [maxFiles].
 */
fun listTelegramTree(
    roots: List<String>,
    children: (String) -> List<TelegramDirEntry>?,
    canonical: (String) -> String = { it.replace('\\', '/') },
    allowed: (String) -> Boolean = { true },
    sinceMillis: Long = 0L,
    maxFiles: Int = TELEGRAM_LIST_MAX_FILES,
    maxDepth: Int = TELEGRAM_LIST_MAX_DEPTH,
): List<AudioCandidateRecord> {
    val out = ArrayList<AudioCandidateRecord>()
    val seen = HashSet<String>()
    for (root in roots) {
        if (out.size >= maxFiles) break
        walkTree(root, 0, children, canonical, allowed, sinceMillis, maxFiles, maxDepth, seen, out)
    }
    return out
}

private fun walkTree(
    directory: String,
    depth: Int,
    children: (String) -> List<TelegramDirEntry>?,
    canonical: (String) -> String,
    allowed: (String) -> Boolean,
    sinceMillis: Long,
    maxFiles: Int,
    maxDepth: Int,
    seen: MutableSet<String>,
    out: MutableList<AudioCandidateRecord>,
) {
    if (depth > maxDepth || out.size >= maxFiles) return
    val canon = runCatching { canonical(directory) }.getOrNull() ?: return
    if (!allowed(canon)) return
    if (!seen.add(canon)) return
    val kids = children(canon) ?: return
    val prefix = canon.trimEnd('/')
    for (child in kids) {
        if (out.size >= maxFiles) return
        if (child.name.isEmpty() || child.name == "." || child.name == "..") continue
        val path = "$prefix/${child.name}"
        if (child.directory) {
            walkTree(path, depth + 1, children, canonical, allowed, sinceMillis, maxFiles, maxDepth, seen, out)
            continue
        }
        if (sinceMillis > 0L && child.lastModifiedMs < sinceMillis) continue
        val keep = when (telegramListDecision(child.name)) {
            TelegramListDecision.Take -> true
            TelegramListDecision.Skip -> false
            TelegramListDecision.Sniff -> sniffAudio(child.head) != null
        }
        if (keep) out += AudioCandidateRecord(path, child.sizeBytes, child.lastModifiedMs)
    }
}
