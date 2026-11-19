// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

/**
 * One choke point for text that comes from song files (ID3, Vorbis, MP4 tags, Telegram captions, file names).
 * Never throws. NUL splits values ("a" NUL "b" -> "a, b"); control, bidi-override and BOM characters are removed;
 * line breaks become spaces; unpaired surrogates become U+FFFD; output is capped at [MAX_TEXT_CHARS].
 * [UNKNOWN_CREDIT_BUCKET] passes through untouched (it is an internal sentinel and is never shown).
 */
object MetadataSanitizer {
    const val MAX_TEXT_CHARS: Int = 512
    private const val MAX_DURATION_MS: Long = 48L * 60 * 60 * 1000
    private val YEAR = Regex("""^(\d{4})(?:\D.*)?$""")

    fun text(raw: String?, maxChars: Int = MAX_TEXT_CHARS): String {
        if (raw == null) return ""
        if (raw == UNKNOWN_CREDIT_BUCKET) return raw
        val segments = mutableListOf<String>()
        val current = StringBuilder()
        fun flush() {
            val segment = collapse(current)
            if (segment.isNotEmpty()) segments += segment
            current.setLength(0)
        }
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch.isHighSurrogate() && i + 1 < raw.length && raw[i + 1].isLowSurrogate()) {
                current.append(ch).append(raw[i + 1])
                i += 2
                continue
            }
            when {
                ch.isSurrogate() -> current.append('\uFFFD')
                ch == '\u0000' -> flush()
                isSpaceControl(ch) -> current.append(' ')
                isDropped(ch) -> Unit
                else -> current.append(ch)
            }
            i++
        }
        flush()
        val joined = segments.joinToString(", ")
        if (joined.length <= maxChars) return joined
        var cut = joined.take((maxChars - 1).coerceAtLeast(0))
        if (cut.isNotEmpty() && cut.last().isHighSurrogate()) cut = cut.dropLast(1)
        return cut.trimEnd() + "\u2026"
    }

    fun hasUnsafeChars(raw: String?): Boolean {
        if (raw == null || raw == UNKNOWN_CREDIT_BUCKET) return false
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch.isHighSurrogate() && i + 1 < raw.length && raw[i + 1].isLowSurrogate()) {
                i += 2
                continue
            }
            if (ch.isSurrogate() || ch == '\u0000' || isSpaceControl(ch) || isDropped(ch)) return true
            i++
        }
        return false
    }

    fun year(raw: String?): Int? {
        val match = YEAR.matchEntire(raw?.trim() ?: return null) ?: return null
        return match.groupValues[1].toInt().takeIf { it in 1..9999 }
    }

    fun trackNumber(raw: String?): Int? =
        raw?.substringBefore('/')?.trim()?.toIntOrNull()?.takeIf { it in 1..9999 }

    fun durationMs(raw: Long?): Long =
        if (raw == null || raw <= 0L || raw > MAX_DURATION_MS) 0L else raw

    private fun isSpaceControl(ch: Char): Boolean =
        ch == '\t' || ch == '\n' || ch == '\r' || ch == '\u000B' || ch == '\u000C' ||
            ch == '\u0085' || ch == '\u2028' || ch == '\u2029'

    private fun isDropped(ch: Char): Boolean {
        val c = ch.code
        return c < 0x20 || c == 0x7F || c in 0x80..0x9F || c in 0x202A..0x202E ||
            c in 0x2066..0x2069 || c == 0xFEFF || c == 0xFFFE || c == 0xFFFF
    }

    private fun collapse(sb: StringBuilder): String {
        val out = StringBuilder(sb.length)
        var space = false
        for (ch in sb) {
            if (ch.isWhitespace()) {
                if (!space && out.isNotEmpty()) out.append(' ')
                space = true
            } else {
                out.append(ch)
                space = false
            }
        }
        return out.toString().trimEnd()
    }
}
