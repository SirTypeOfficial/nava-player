// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

/**
 * Lyrics text from a file head (the same 256 KiB window as ReplayGain).
 * Reads ID3v2.3/2.4 SYLT (milliseconds only) and USLT, Vorbis `LYRICS` /
 * `UNSYNCEDLYRICS`, and an MP4 `©lyr` data atom. Extracted text is capped
 * at 64 KiB. Returns null when those tags are absent.
 */
fun lyricsTextFromBytes(bytes: ByteArray): String? {
    if (bytes.isEmpty()) return null
    val frames = id3Frames(bytes)
    frames.firstOrNull { it.id == "SYLT" }?.let { readSylt(it.data) }?.let { return it }
    frames.firstOrNull { it.id == "USLT" }?.let { readUslt(it.data) }?.let { return it }
    vorbisLyrics(bytes)?.let { return it }
    return mp4Lyrics(bytes)
}

private const val LYRICS_TEXT_CAP = 64 * 1024
private const val LYRICS_VALUE_CAP = 64 * 1024

private class Id3Frame(val id: String, val data: ByteArray)

private fun id3Frames(bytes: ByteArray): List<Id3Frame> {
    if (bytes.size < 10) return emptyList()
    if (bytes[0] != 'I'.code.toByte() || bytes[1] != 'D'.code.toByte() || bytes[2] != '3'.code.toByte()) {
        return emptyList()
    }
    val version = bytes[3].toInt() and 0xFF
    if (version !in 3..4) return emptyList()
    val synchsafe = version >= 4
    val tagSize = synchsafeSize(bytes, 6)
    val end = minOf(bytes.size, 10 + tagSize)
    var pos = 10
    val flags = bytes[5].toInt() and 0xFF
    if ((flags and 0x40) != 0 && pos + 4 <= end) {
        val ext = if (synchsafe) synchsafeSize(bytes, pos) else be32(bytes, pos)
        val skip = if (synchsafe) 4 + ext else ext
        if (ext < 0 || skip < 4 || pos + skip > end) return emptyList()
        pos += skip
    }
    val frames = mutableListOf<Id3Frame>()
    while (pos + 10 <= end) {
        val id = latin1(bytes.copyOfRange(pos, pos + 4))
        if (id[0] == '\u0000') break
        if (id.length != 4 || id.any { it !in 'A'..'Z' && it !in '0'..'9' }) break
        val size = if (synchsafe) synchsafeSize(bytes, pos + 4) else be32(bytes, pos + 4)
        val dataStart = pos + 10
        if (size < 0 || dataStart > end || size > end - dataStart) break
        frames += Id3Frame(id, bytes.copyOfRange(dataStart, dataStart + size))
        pos = dataStart + size
    }
    return frames
}

private fun readUslt(data: ByteArray): String? {
    if (data.size < 5) return null
    val encoding = data[0].toInt() and 0xFF
    val textStart = indexAfterTerminator(data, 4, encoding)
    return decodeLyrics(data, textStart, data.size, encoding)
}

private fun readSylt(data: ByteArray): String? {
    if (data.size < 6) return null
    val encoding = data[0].toInt() and 0xFF
    val format = data[4].toInt() and 0xFF
    if (format != 2) return null
    var index = indexAfterTerminator(data, 6, encoding)
    val lines = mutableListOf<String>()
    var guard = 0
    val width = terminatorWidth(encoding)
    while (guard++ < 4_000 && index + width + 4 <= data.size) {
        val textStart = index
        val after = indexAfterTerminator(data, index, encoding)
        if (after <= textStart || after + 4 > data.size) break
        val text = decodeLyrics(data, textStart, after - width, encoding).orEmpty()
        val time = be32Long(data, after)
        index = after + 4
        if (text.isEmpty() || time < 0L) continue
        lines += "[${formatStamp(time)}]$text"
    }
    if (lines.isEmpty()) return null
    return lines.joinToString("\n")
}

private fun vorbisLyrics(bytes: ByteArray): String? {
    valueAfterKey(bytes, "LYRICS=")?.let { return it }
    return valueAfterKey(bytes, "UNSYNCEDLYRICS=")
}

private fun valueAfterKey(bytes: ByteArray, key: String): String? {
    val needle = key.encodeToByteArray()
    var from = 0
    while (from < bytes.size) {
        val at = indexOfBytes(bytes, needle, from, ignoreCase = true) ?: return null
        if (key.equals("LYRICS=", ignoreCase = true) && precededBy(bytes, at, "UNSYNCED")) {
            from = at + needle.size
            continue
        }
        if (at >= 4) {
            val len = le32(bytes, at - 4)
            if (len in needle.size until LYRICS_VALUE_CAP && at + len <= bytes.size) {
                val value = bytes.decodeToString(at + needle.size, at + len).trim('\u0000', '\n', '\r', ' ')
                if (value.isNotEmpty()) return value.take(LYRICS_TEXT_CAP)
            }
        }
        var end = at + needle.size
        val limit = minOf(bytes.size, at + needle.size + LYRICS_VALUE_CAP)
        while (end < limit) {
            val value = bytes[end].toInt() and 0xFF
            if (value == 0 || value == '\n'.code) break
            end++
        }
        val scanned = bytes.decodeToString(at + needle.size, end).trim()
        if (scanned.isNotEmpty()) return scanned.take(LYRICS_TEXT_CAP)
        from = at + needle.size
    }
    return null
}

private val mp4LyrType = byteArrayOf(0xA9.toByte(), 'l'.code.toByte(), 'y'.code.toByte(), 'r'.code.toByte())

private fun mp4Lyrics(bytes: ByteArray): String? {
    val dataType = "data".encodeToByteArray()
    var from = 0
    while (from < bytes.size) {
        val at = indexOfBytes(bytes, mp4LyrType, from) ?: return null
        val dataAt = indexOfBytes(bytes, dataType, at + 4) ?: return null
        if (dataAt < 4 || dataAt - at > 32) {
            from = at + 4
            continue
        }
        val dataSize = be32(bytes, dataAt - 4)
        val textStart = dataAt + 4 + 8
        val textEnd = dataAt - 4 + dataSize
        if (dataSize >= 16 && textEnd > textStart && textEnd <= bytes.size) {
            val text = bytes.decodeToString(textStart, textEnd).trim('\u0000').trim()
            if (text.isNotEmpty()) return text.take(LYRICS_TEXT_CAP)
        }
        from = at + 4
    }
    return null
}

private fun decodeLyrics(data: ByteArray, start: Int, end: Int, encoding: Int): String? {
    if (start < 0 || end > data.size || end <= start) return null
    val slice = data.copyOfRange(start, end)
    val text = when (encoding) {
        0 -> latin1(slice)
        1 -> utf16(slice)
        2 -> utf16be(slice)
        else -> slice.decodeToString()
    }.trim('\u0000', '\uFEFF').trim()
    if (text.isEmpty()) return null
    return text.take(LYRICS_TEXT_CAP)
}

private fun terminatorWidth(encoding: Int): Int = if (encoding == 1 || encoding == 2) 2 else 1

private fun indexAfterTerminator(data: ByteArray, start: Int, encoding: Int): Int {
    val width = terminatorWidth(encoding)
    var index = start
    while (index + width <= data.size) {
        var zeros = true
        for (step in 0 until width) {
            if (data[index + step].toInt() != 0) zeros = false
        }
        if (zeros) return index + width
        index += width
    }
    return data.size
}

private fun utf16(slice: ByteArray): String {
    if (slice.size >= 2 && slice[0] == 0xFE.toByte() && slice[1] == 0xFF.toByte()) {
        return utf16be(slice.copyOfRange(2, slice.size))
    }
    if (slice.size >= 2 && slice[0] == 0xFF.toByte() && slice[1] == 0xFE.toByte()) {
        return utf16le(slice.copyOfRange(2, slice.size))
    }
    return utf16le(slice)
}

private fun utf16be(slice: ByteArray): String = buildString {
    var index = 0
    while (index + 1 < slice.size) {
        val unit = ((slice[index].toInt() and 0xFF) shl 8) or (slice[index + 1].toInt() and 0xFF)
        append(unit.toChar())
        index += 2
    }
}

private fun utf16le(slice: ByteArray): String = buildString {
    var index = 0
    while (index + 1 < slice.size) {
        val unit = (slice[index].toInt() and 0xFF) or ((slice[index + 1].toInt() and 0xFF) shl 8)
        append(unit.toChar())
        index += 2
    }
}

private fun latin1(bytes: ByteArray): String = buildString(bytes.size) {
    for (byte in bytes) append((byte.toInt() and 0xFF).toChar())
}

private fun formatStamp(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val minutes = clamped / 60_000L
    val seconds = (clamped % 60_000L) / 1_000L
    val hundredths = (clamped % 1_000L) / 10L
    return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}.${hundredths.toString().padStart(2, '0')}"
}

private fun synchsafeSize(bytes: ByteArray, offset: Int): Int {
    if (offset + 4 > bytes.size) return 0
    var value = 0
    for (step in 0 until 4) {
        value = (value shl 7) or (bytes[offset + step].toInt() and 0x7F)
    }
    return value
}

private fun be32(bytes: ByteArray, offset: Int): Int {
    val value = be32Long(bytes, offset)
    if (value < 0L || value > Int.MAX_VALUE) return -1
    return value.toInt()
}

private fun be32Long(bytes: ByteArray, offset: Int): Long {
    if (offset + 4 > bytes.size) return -1L
    return ((bytes[offset].toLong() and 0xFF) shl 24) or
        ((bytes[offset + 1].toLong() and 0xFF) shl 16) or
        ((bytes[offset + 2].toLong() and 0xFF) shl 8) or
        (bytes[offset + 3].toLong() and 0xFF)
}

private fun le32(bytes: ByteArray, offset: Int): Int {
    if (offset + 4 > bytes.size) return -1
    val value = (bytes[offset].toLong() and 0xFF) or
        ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
        ((bytes[offset + 2].toLong() and 0xFF) shl 16) or
        ((bytes[offset + 3].toLong() and 0xFF) shl 24)
    if (value > Int.MAX_VALUE) return -1
    return value.toInt()
}

private fun precededBy(bytes: ByteArray, at: Int, word: String): Boolean {
    if (at < word.length) return false
    return matchesAt(bytes, at - word.length, word.encodeToByteArray(), ignoreCase = true)
}

private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, from: Int, ignoreCase: Boolean = false): Int? {
    if (needle.isEmpty() || from > haystack.size - needle.size) return null
    var index = from.coerceAtLeast(0)
    val last = haystack.size - needle.size
    while (index <= last) {
        if (matchesAt(haystack, index, needle, ignoreCase)) return index
        index++
    }
    return null
}

private fun matchesAt(haystack: ByteArray, at: Int, needle: ByteArray, ignoreCase: Boolean): Boolean {
    for (index in needle.indices) {
        val left = haystack[at + index].toInt() and 0xFF
        val right = needle[index].toInt() and 0xFF
        if (left == right) continue
        if (!ignoreCase) return false
        if (left.toChar().lowercaseChar() != right.toChar().lowercaseChar()) return false
    }
    return true
}
