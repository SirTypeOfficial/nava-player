// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

enum class AudioMagic {
    Id3,
    Mp3,
    Flac,
    Ogg,
    Opus,
    Wav,
    M4a,
    Amr,
}

/** True when the bytes are a known audio header, including extension-less Telegram files. */
fun sniffAudio(head: ByteArray): AudioMagic? {
    if (head.isEmpty()) return null
    if (startsWith(head, "ID3")) return AudioMagic.Id3
    if (startsWith(head, "fLaC")) return AudioMagic.Flac
    if (startsWith(head, "#!AMR-WB") || startsWith(head, "#!AMR")) return AudioMagic.Amr
    if (startsWith(head, "RIFF") && containsAt(head, 8, "WAVE")) return AudioMagic.Wav
    if (startsWith(head, "OggS")) {
        val window = head.copyOfRange(0, minOf(head.size, 96))
        return if (window.indexOfAscii("OpusHead") >= 0) AudioMagic.Opus else AudioMagic.Ogg
    }
    if (isM4a(head)) return AudioMagic.M4a
    if (isMp3Frame(head)) return AudioMagic.Mp3
    return null
}

fun isAudioPayload(mimeType: String?, head: ByteArray): Boolean {
    if (mimeType?.trim()?.startsWith("audio/", ignoreCase = true) == true) return true
    return sniffAudio(head) != null
}

fun mimeForMagic(magic: AudioMagic): String = when (magic) {
    AudioMagic.Id3, AudioMagic.Mp3 -> "audio/mpeg"
    AudioMagic.Flac -> "audio/flac"
    AudioMagic.Ogg -> "audio/ogg"
    AudioMagic.Opus -> "audio/opus"
    AudioMagic.Wav -> "audio/wav"
    AudioMagic.M4a -> "audio/mp4"
    AudioMagic.Amr -> "audio/amr"
}

private fun isM4a(head: ByteArray): Boolean {
    if (head.size < 12) return false
    if (!containsAt(head, 4, "ftyp")) return false
    val brand = ascii(head, 8, 4)
    if (brand.startsWith("M4A") || brand.startsWith("M4B") || brand.startsWith("M4P")) return true
    val window = ascii(head, 0, minOf(head.size, 64))
    return "mp4a" in window || "M4A" in window
}

private fun isMp3Frame(head: ByteArray): Boolean {
    if (head.size < 2) return false
    val first = head[0].toInt() and 0xFF
    val second = head[1].toInt() and 0xFF
    return first == 0xFF && second and 0xE0 == 0xE0 && second != 0xFF
}

private fun startsWith(head: ByteArray, text: String): Boolean = containsAt(head, 0, text)

private fun containsAt(head: ByteArray, offset: Int, text: String): Boolean {
    if (offset < 0 || offset + text.length > head.size) return false
    for (index in text.indices) {
        if (head[offset + index].toInt().toChar() != text[index]) return false
    }
    return true
}

private fun ascii(head: ByteArray, offset: Int, length: Int): String {
    if (offset >= head.size || length <= 0) return ""
    val end = minOf(head.size, offset + length)
    return head.copyOfRange(offset, end).decodeToString()
}

private fun ByteArray.indexOfAscii(text: String): Int {
    if (text.isEmpty() || size < text.length) return -1
    for (start in 0..size - text.length) {
        if (containsAt(this, start, text)) return start
    }
    return -1
}
