// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import io.github.sirtypeofficial.nava.model.SourceKind
import kotlinx.coroutines.CancellationException

const val LYRICS_MISS_TTL_MS: Long = 7L * 24L * 60L * 60L * 1000L

data class LyricsRequest(
    val source: SourceKind,
    val copyId: String,
    val path: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
)

sealed interface LyricsLoad {
    data class Found(val lyrics: Lyrics) : LyricsLoad
    data object None : LyricsLoad
    data object Unavailable : LyricsLoad
}

enum class StoredLyricsKind { Text, Instrumental, Miss }

data class StoredLyrics(
    val kind: StoredLyricsKind,
    val storedAtMs: Long,
    val text: String = "",
)

interface LyricsResultStore {
    fun read(key: String): StoredLyrics?
    fun write(key: String, value: StoredLyrics)
}

fun lyricsCacheKey(query: LrcLibQuery): String {
    val raw = "${query.title}\u0000${query.artist}\u0000${query.album}\u0000${query.durationSec}"
    var hash = 0xcbf29ce484222325UL
    val prime = 0x100000001b3UL
    for (byte in raw.encodeToByteArray()) {
        hash = hash xor byte.toUByte().toULong()
        hash *= prime
    }
    return hash.toString(16)
}

fun storedLyricsFresh(value: StoredLyrics, nowMs: Long): Boolean = when (value.kind) {
    StoredLyricsKind.Miss -> nowMs >= value.storedAtMs && nowMs - value.storedAtMs < LYRICS_MISS_TTL_MS
    else -> true
}

fun encodeStoredLyrics(value: StoredLyrics): String {
    val text = buildString(value.text.length) {
        for (ch in value.text) {
            when (ch) {
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                else -> append(ch)
            }
        }
    }
    return "v1\n${value.kind.name}\n${value.storedAtMs}\n$text"
}

fun decodeStoredLyrics(raw: String): StoredLyrics? {
    val lines = raw.split('\n', limit = 4)
    if (lines.size < 4 || lines[0] != "v1") return null
    val kind = StoredLyricsKind.entries.firstOrNull { it.name == lines[1] } ?: return null
    val storedAt = lines[2].toLongOrNull() ?: return null
    return StoredLyrics(kind, storedAt, unescapeStored(lines[3]))
}

/**
 * Sidecar and embedded text come from [offline] (that reader already prefers
 * the sidecar). Online runs only after that miss, and only in
 * [LyricsSource.OfflineAndOnline]. A network failure is [LyricsLoad.Unavailable]
 * and is not stored.
 */
suspend fun loadTrackLyrics(
    request: LyricsRequest,
    mode: LyricsSource,
    offline: TrackLyricsReader?,
    online: (suspend (LrcLibQuery) -> LrcLibOutcome)?,
    store: LyricsResultStore?,
    nowMs: Long,
): LyricsLoad {
    if (request.source != SourceKind.Telegram) {
        val raw = try {
            offline?.read(request.source, request.copyId, request.path)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        val parsed = raw?.let(::parseLrc)
        if (parsed != null) return LyricsLoad.Found(parsed)
    }
    if (mode != LyricsSource.OfflineAndOnline || online == null) return LyricsLoad.None
    val title = request.title.trim()
    if (title.isEmpty() || request.durationMs <= 0L) return LyricsLoad.Unavailable
    val query = LrcLibQuery(
        title = title,
        artist = request.artist.trim(),
        album = request.album.trim(),
        durationSec = lyricsDurationSeconds(request.durationMs),
    )
    val key = lyricsCacheKey(query)
    val cached = store?.read(key)
    if (cached != null && storedLyricsFresh(cached, nowMs)) {
        if (cached.kind == StoredLyricsKind.Miss) return LyricsLoad.None
        val restored = lyricsFromStored(cached)
        if (restored != null) return LyricsLoad.Found(restored)
    }
    val outcome = try {
        online(query)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        LrcLibOutcome.Unavailable
    }
    return when (outcome) {
        is LrcLibOutcome.Text -> {
            val parsed = parseLrc(outcome.raw)?.copy(fromLrcLib = true)
            if (parsed == null) {
                LyricsLoad.None
            } else {
                store?.write(key, StoredLyrics(StoredLyricsKind.Text, nowMs, outcome.raw))
                LyricsLoad.Found(parsed)
            }
        }
        LrcLibOutcome.Instrumental -> {
            store?.write(key, StoredLyrics(StoredLyricsKind.Instrumental, nowMs))
            LyricsLoad.Found(
                Lyrics(lines = emptyList(), synced = false, fromLrcLib = true, instrumental = true),
            )
        }
        LrcLibOutcome.NotFound -> {
            store?.write(key, StoredLyrics(StoredLyricsKind.Miss, nowMs))
            LyricsLoad.None
        }
        LrcLibOutcome.Unavailable -> LyricsLoad.Unavailable
    }
}

private fun lyricsFromStored(stored: StoredLyrics): Lyrics? = when (stored.kind) {
    StoredLyricsKind.Text -> parseLrc(stored.text)?.copy(fromLrcLib = true)
    StoredLyricsKind.Instrumental ->
        Lyrics(lines = emptyList(), synced = false, fromLrcLib = true, instrumental = true)
    StoredLyricsKind.Miss -> null
}

private fun unescapeStored(raw: String): String = buildString(raw.length) {
    var index = 0
    while (index < raw.length) {
        if (raw[index] == '\\' && index + 1 < raw.length) {
            when (raw[index + 1]) {
                '\\' -> append('\\')
                'n' -> append('\n')
                'r' -> append('\r')
                else -> append(raw[index + 1])
            }
            index += 2
        } else {
            append(raw[index])
            index++
        }
    }
}
