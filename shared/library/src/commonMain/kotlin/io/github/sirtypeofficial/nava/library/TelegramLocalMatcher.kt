// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.dedup.fastHash
import io.github.sirtypeofficial.nava.telegram.TelegramAudio

const val TELEGRAM_HEAD_BYTES: Int = 65_536
const val TELEGRAM_DURATION_TOLERANCE_MS: Long = 2_000L

enum class MatchStrength { Strong, Probable, Ambiguous, None }

data class LocalCandidate(
    val id: String,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val title: String,
    val artist: String,
    val path: String,
    val headHash: String? = null,
    val telegramDownload: Boolean = false,
)

data class MatchResult(
    val candidateId: String?,
    val strength: MatchStrength,
    val reason: String,
)

object TelegramLocalMatcher {
    fun match(
        audio: TelegramAudio,
        candidates: List<LocalCandidate>,
        remoteHeadHash: String? = null,
    ): MatchResult {
        if (audio.size <= 0L) return MatchResult(null, MatchStrength.None, "different-size")
        val sameSize = candidates.filter { it.sizeBytes == audio.size }
        if (sameSize.isEmpty()) return MatchResult(null, MatchStrength.None, "different-size")
        val byName = sameSize.filter { fileNamesEqual(audio.fileName, it) }
        if (byName.isNotEmpty()) return choose(byName, remoteHeadHash, MatchStrength.Strong, "file-name")
        val byTitle = sameSize.filter { durationClose(audio, it) && metadataEqual(audio, it) }
        if (byTitle.isNotEmpty()) return choose(byTitle, remoteHeadHash, MatchStrength.Strong, "size-duration-title")
        if (sameSize.size == 1 && durationClose(audio, sameSize.single())) {
            return MatchResult(sameSize.single().id, MatchStrength.Probable, "size-duration-only")
        }
        if (sameSize.size > 1) return MatchResult(null, MatchStrength.Ambiguous, "ambiguous")
        return MatchResult(null, MatchStrength.None, "duration")
    }

    /**
     * Hash of the first 64 KiB, using [fastHash] with an empty tail.
     * Callers pass the same value on both sides of a tie.
     */
    fun headHash(sizeBytes: Long, head: ByteArray): String {
        val slice = if (head.size <= TELEGRAM_HEAD_BYTES) head else head.copyOf(TELEGRAM_HEAD_BYTES)
        return fastHash(sizeBytes, slice, ByteArray(0))
    }
}

internal fun normalizeFileName(raw: String): String {
    val base = raw.substringAfterLast('/').substringAfterLast('\\').trim()
    if (base.isEmpty()) return ""
    val composed = nfc(base)
    val dot = composed.lastIndexOf('.')
    val stem = if (dot > 0) composed.substring(0, dot) else composed
    val extension = if (dot > 0) composed.substring(dot + 1) else ""
    var stripped = stem.trim()
    while (true) {
        val next = DUPLICATE_SUFFIX.replace(stripped, "").trim()
        if (next.isEmpty() || next == stripped) break
        stripped = next
    }
    val name = if (extension.isEmpty()) stripped else "$stripped.$extension"
    return name.lowercase()
}

private fun fileNamesEqual(remoteName: String, candidate: LocalCandidate): Boolean {
    val wanted = normalizeFileName(remoteName)
    if (wanted.isEmpty()) return false
    val names = listOf(candidate.displayName, candidate.path.substringAfterLast('/'))
    return names.any { normalizeFileName(it) == wanted }
}

private fun metadataEqual(audio: TelegramAudio, candidate: LocalCandidate): Boolean {
    val title = foldLabel(audio.title)
    val other = foldLabel(candidate.title)
    if (title.isEmpty() || title != other) return false
    val performer = foldLabel(audio.performer)
    val artist = foldLabel(candidate.artist)
    return performer == artist
}

private fun durationClose(audio: TelegramAudio, candidate: LocalCandidate): Boolean {
    if (audio.durationSec <= 0 || candidate.durationMs <= 0L) return false
    val remoteMs = audio.durationSec.toLong() * 1_000L
    return kotlin.math.abs(remoteMs - candidate.durationMs) <= TELEGRAM_DURATION_TOLERANCE_MS
}

private fun foldLabel(value: String): String =
    nfc(value).lowercase().replace(WHITESPACE, " ").trim()

private fun choose(
    options: List<LocalCandidate>,
    remoteHeadHash: String?,
    strength: MatchStrength,
    reason: String,
): MatchResult {
    if (options.size == 1) return MatchResult(options.single().id, strength, reason)
    if (!remoteHeadHash.isNullOrBlank()) {
        val hashed = options.filter { candidate ->
            val hash = candidate.headHash
            !hash.isNullOrBlank() && hash.equals(remoteHeadHash, ignoreCase = true)
        }
        if (hashed.size == 1) return MatchResult(hashed.single().id, strength, "head-hash")
        if (hashed.size > 1) {
            val folder = hashed.singleOrNull { it.telegramDownload }
            if (folder != null) return MatchResult(folder.id, strength, "telegram-folder")
            return MatchResult(null, MatchStrength.Ambiguous, "ambiguous")
        }
    }
    val folders = options.filter { it.telegramDownload }
    if (folders.size == 1) return MatchResult(folders.single().id, strength, "telegram-folder")
    return MatchResult(null, MatchStrength.Ambiguous, "ambiguous")
}

private val DUPLICATE_SUFFIX = Regex("""(?: \(\d+\)|_\d+)$""")
private val WHITESPACE = Regex("\\s+")
