// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

/**
 * Reads ReplayGain from a file head. Vorbis comments are `KEY=value`. ID3 TXXX
 * stores the description and the value with a null between them. UTF-16 tags are
 * handled by dropping zero bytes and scanning the collapsed text. The scanner
 * only passes the first 256 KiB, so a tag later in the file is missed until the
 * file changes and is read again.
 */
fun replayGainTagsFromBytes(bytes: ByteArray): ReplayGainTags {
    if (bytes.isEmpty()) return ReplayGainTags()
    val latin = buildString(bytes.size) {
        for (byte in bytes) append((byte.toInt() and 0xFF).toChar())
    }
    val collapsed = buildString(bytes.size) {
        for (byte in bytes) {
            val value = byte.toInt() and 0xFF
            if (value != 0) append(value.toChar())
        }
    }
    val text = if (collapsed == latin) latin else "$latin\n$collapsed"
    return ReplayGainTags(
        trackGainDb = firstGain(text, "REPLAYGAIN_TRACK_GAIN"),
        trackPeak = firstPeak(text, "REPLAYGAIN_TRACK_PEAK"),
        albumGainDb = firstGain(text, "REPLAYGAIN_ALBUM_GAIN"),
        albumPeak = firstPeak(text, "REPLAYGAIN_ALBUM_PEAK"),
    )
}

private fun firstGain(text: String, key: String): Float? = firstNumber(text, key, peak = false)

private fun firstPeak(text: String, key: String): Float? = firstNumber(text, key, peak = true)

private fun firstNumber(text: String, key: String, peak: Boolean): Float? {
    val haystack = text.lowercase()
    val needle = key.lowercase()
    var from = 0
    while (from <= haystack.length - needle.length) {
        val at = haystack.indexOf(needle, from)
        if (at < 0) return null
        var index = at + needle.length
        while (index < text.length && text[index].isGainSeparator()) index++
        val sign = if (index < text.length && (text[index] == '+' || text[index] == '-')) {
            text[index]
        } else {
            null
        }
        if (sign != null) index++
        val start = index
        var digits = false
        var dotted = false
        while (index < text.length) {
            val c = text[index]
            when {
                c.isDigit() -> {
                    digits = true
                    index++
                }
                (c == '.' || c == ',') && !dotted -> {
                    dotted = true
                    index++
                }
                else -> break
            }
        }
        if (digits) {
            val token = buildString {
                if (sign == '-') append('-')
                append(text.substring(start, index).replace(',', '.'))
            }
            val value = token.toFloatOrNull()
            if (value != null && (!peak || value >= 0f)) return value
        }
        from = at + needle.length
    }
    return null
}

private fun Char.isGainSeparator(): Boolean =
    this == '\u0000' || this == '=' || this == ':' || this == '"' || this == '\'' || isWhitespace()
