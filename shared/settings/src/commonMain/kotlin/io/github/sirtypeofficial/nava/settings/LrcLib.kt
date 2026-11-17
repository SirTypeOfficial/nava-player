// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import kotlinx.coroutines.CancellationException

const val LRCLIB_TIMEOUT_MS = 8_000

private const val LRCLIB_DURATION_WINDOW_SEC = 3

fun lrcLibUserAgent(versionName: String): String =
    "Nava/$versionName (https://github.com/SirTypeOfficial/nava-player)"

fun lyricsDurationSeconds(durationMs: Long): Int {
    if (durationMs <= 0L) return 0
    val rounded = (durationMs + 500L) / 1000L
    return if (rounded > Int.MAX_VALUE) Int.MAX_VALUE else rounded.toInt()
}

data class LrcLibQuery(
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Int,
) {
    fun getPath(): String =
        "/api/get?track_name=${encodeQuery(title)}" +
            "&artist_name=${encodeQuery(artist)}" +
            "&album_name=${encodeQuery(album)}" +
            "&duration=$durationSec"

    fun searchPath(): String =
        "/api/search?track_name=${encodeQuery(title)}&artist_name=${encodeQuery(artist)}"
}

fun encodeQuery(value: String): String {
    val out = StringBuilder(value.length)
    for (byte in value.encodeToByteArray()) {
        val bits = byte.toInt() and 0xFF
        val ch = bits.toChar()
        val plain = ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9' ||
            ch == '-' || ch == '_' || ch == '.' || ch == '~'
        if (plain) {
            out.append(ch)
        } else {
            out.append('%')
            out.append(HEX[bits ushr 4])
            out.append(HEX[bits and 0x0F])
        }
    }
    return out.toString()
}

sealed interface LrcLibOutcome {
    data class Text(val raw: String) : LrcLibOutcome
    data object Instrumental : LrcLibOutcome
    data object NotFound : LrcLibOutcome
    data object Unavailable : LrcLibOutcome
}

data class LrcLibHttpResult(val status: Int, val body: String)

/**
 * One GET. A 404 may try `/api/search` once and keep the hit whose duration
 * is within 3 seconds. Any other failure is [LrcLibOutcome.Unavailable].
 */
class LrcLibGateway(
    private val fetch: (String) -> LrcLibHttpResult,
) {
    fun lookup(query: LrcLibQuery): LrcLibOutcome {
        val got = call(query.getPath()) ?: return LrcLibOutcome.Unavailable
        when (got.status) {
            200 -> return outcomeFromBody(got.body)
            404 -> Unit
            else -> return LrcLibOutcome.Unavailable
        }
        val search = call(query.searchPath()) ?: return LrcLibOutcome.Unavailable
        return when (search.status) {
            200 -> pickSearch(search.body, query.durationSec)
            404 -> LrcLibOutcome.NotFound
            else -> LrcLibOutcome.Unavailable
        }
    }

    private fun call(path: String): LrcLibHttpResult? = try {
        fetch(path)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}

internal fun outcomeFromBody(body: String): LrcLibOutcome {
    val obj = parseJson(body) as? JsonToken.Obj ?: return LrcLibOutcome.Unavailable
    return outcomeFromObject(obj)
}

internal fun pickSearch(body: String, durationSec: Int): LrcLibOutcome {
    val items = parseJson(body) as? JsonToken.Arr ?: return LrcLibOutcome.Unavailable
    var best: JsonToken.Obj? = null
    var bestDelta = Int.MAX_VALUE
    for (item in items.values) {
        val obj = item as? JsonToken.Obj ?: continue
        val duration = (obj.fields["duration"] as? JsonToken.Num)?.value ?: continue
        val seconds = kotlin.math.round(duration).toInt()
        val delta = kotlin.math.abs(seconds - durationSec)
        if (delta <= LRCLIB_DURATION_WINDOW_SEC && delta < bestDelta) {
            bestDelta = delta
            best = obj
        }
    }
    return best?.let(::outcomeFromObject) ?: LrcLibOutcome.NotFound
}

private fun outcomeFromObject(obj: JsonToken.Obj): LrcLibOutcome {
    if ((obj.fields["instrumental"] as? JsonToken.Bool)?.value == true) {
        return LrcLibOutcome.Instrumental
    }
    val synced = (obj.fields["syncedLyrics"] as? JsonToken.Str)?.value?.takeIf { it.isNotBlank() }
    val plain = (obj.fields["plainLyrics"] as? JsonToken.Str)?.value?.takeIf { it.isNotBlank() }
    val text = synced ?: plain
    return if (text == null) LrcLibOutcome.NotFound else LrcLibOutcome.Text(text)
}

internal sealed interface JsonToken {
    data class Obj(val fields: Map<String, JsonToken>) : JsonToken
    data class Arr(val values: List<JsonToken>) : JsonToken
    data class Str(val value: String) : JsonToken
    data class Num(val value: Double) : JsonToken
    data class Bool(val value: Boolean) : JsonToken
    data object Null : JsonToken
}

internal fun parseJson(raw: String): JsonToken? = try {
    val parser = JsonParser(raw)
    parser.skipWs()
    if (parser.eof()) null else parser.value()
} catch (_: IllegalArgumentException) {
    null
}

private class JsonParser(private val text: String) {
    private var i = 0

    fun eof(): Boolean = i >= text.length

    fun skipWs() {
        while (i < text.length && text[i].isWhitespace()) i++
    }

    fun value(): JsonToken {
        skipWs()
        if (eof()) fail()
        return when (text[i]) {
            '{' -> obj()
            '[' -> arr()
            '"' -> JsonToken.Str(string())
            't' -> literal("true", JsonToken.Bool(true))
            'f' -> literal("false", JsonToken.Bool(false))
            'n' -> literal("null", JsonToken.Null)
            else -> number()
        }
    }

    private fun obj(): JsonToken.Obj {
        i++
        val fields = linkedMapOf<String, JsonToken>()
        skipWs()
        if (i < text.length && text[i] == '}') {
            i++
            return JsonToken.Obj(fields)
        }
        while (true) {
            skipWs()
            if (i >= text.length || text[i] != '"') fail()
            val name = string()
            skipWs()
            if (i >= text.length || text[i] != ':') fail()
            i++
            fields[name] = value()
            skipWs()
            if (i >= text.length) fail()
            when (text[i]) {
                ',' -> i++
                '}' -> {
                    i++
                    return JsonToken.Obj(fields)
                }
                else -> fail()
            }
        }
    }

    private fun arr(): JsonToken.Arr {
        i++
        val values = mutableListOf<JsonToken>()
        skipWs()
        if (i < text.length && text[i] == ']') {
            i++
            return JsonToken.Arr(values)
        }
        while (true) {
            values += value()
            skipWs()
            if (i >= text.length) fail()
            when (text[i]) {
                ',' -> i++
                ']' -> {
                    i++
                    return JsonToken.Arr(values)
                }
                else -> fail()
            }
        }
    }

    private fun string(): String {
        if (i >= text.length || text[i] != '"') fail()
        i++
        val out = StringBuilder()
        while (i < text.length) {
            when (val ch = text[i]) {
                '"' -> {
                    i++
                    return out.toString()
                }
                '\\' -> {
                    i++
                    if (i >= text.length) fail()
                    when (val escaped = text[i]) {
                        '"', '\\', '/' -> out.append(escaped)
                        'b' -> out.append('\b')
                        'f' -> out.append('\u000C')
                        'n' -> out.append('\n')
                        'r' -> out.append('\r')
                        't' -> out.append('\t')
                        'u' -> {
                            if (i + 4 >= text.length) fail()
                            val hex = text.substring(i + 1, i + 5)
                            val code = hex.toIntOrNull(16) ?: fail()
                            out.append(code.toChar())
                            i += 4
                        }
                        else -> fail()
                    }
                    i++
                }
                else -> {
                    out.append(ch)
                    i++
                }
            }
        }
        fail()
    }

    private fun number(): JsonToken.Num {
        val start = i
        if (text[i] == '-') i++
        if (i >= text.length || !text[i].isDigit()) fail()
        while (i < text.length && text[i].isDigit()) i++
        if (i < text.length && text[i] == '.') {
            i++
            if (i >= text.length || !text[i].isDigit()) fail()
            while (i < text.length && text[i].isDigit()) i++
        }
        if (i < text.length && (text[i] == 'e' || text[i] == 'E')) {
            i++
            if (i < text.length && (text[i] == '+' || text[i] == '-')) i++
            if (i >= text.length || !text[i].isDigit()) fail()
            while (i < text.length && text[i].isDigit()) i++
        }
        val number = text.substring(start, i).toDoubleOrNull() ?: fail()
        return JsonToken.Num(number)
    }

    private fun <T : JsonToken> literal(expected: String, token: T): T {
        if (!text.startsWith(expected, i)) fail()
        val after = i + expected.length
        if (after < text.length && text[after].isLetterOrDigit()) fail()
        i = after
        return token
    }

    private fun fail(): Nothing = throw IllegalArgumentException("json")
}

private const val HEX = "0123456789ABCDEF"
