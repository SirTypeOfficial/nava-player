// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AudioMagicTest {
    @Test
    fun eachAudioHeaderMatchesAndPlainBytesDoNot() {
        assertEquals(AudioMagic.Id3, sniffAudio("ID3".encodeToByteArray() + ByteArray(8)))
        assertEquals(AudioMagic.Mp3, sniffAudio(byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0)))
        assertEquals(AudioMagic.Flac, sniffAudio("fLaC".encodeToByteArray() + ByteArray(4)))
        assertEquals(AudioMagic.Ogg, sniffAudio("OggS".encodeToByteArray() + ByteArray(16)))
        val opus = "OggS".encodeToByteArray() + ByteArray(24) + "OpusHead".encodeToByteArray()
        assertEquals(AudioMagic.Opus, sniffAudio(opus))
        val wav = "RIFF".encodeToByteArray() + byteArrayOf(0, 0, 0, 0) + "WAVE".encodeToByteArray()
        assertEquals(AudioMagic.Wav, sniffAudio(wav))
        val m4a = byteArrayOf(0, 0, 0, 32) + "ftyp".encodeToByteArray() + "M4A ".encodeToByteArray()
        assertEquals(AudioMagic.M4a, sniffAudio(m4a))
        assertEquals(AudioMagic.Amr, sniffAudio("#!AMR\n".encodeToByteArray()))
        assertEquals(AudioMagic.Amr, sniffAudio("#!AMR-WB\n".encodeToByteArray()))
        assertNull(sniffAudio("%PDF-1.4".encodeToByteArray()))
        assertNull(sniffAudio("Hello".encodeToByteArray()))
        assertNull(sniffAudio(byteArrayOf()))
        assertNull(sniffAudio(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)))
        assertTrue(isAudioPayload("audio/mpeg", byteArrayOf()))
        assertTrue(isAudioPayload("application/octet-stream", "fLaC".encodeToByteArray()))
        assertFalse(isAudioPayload("application/pdf", "%PDF".encodeToByteArray()))
        assertFalse(isAudioPayload(null, "not-audio".encodeToByteArray()))
    }
}
