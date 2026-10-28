// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LyricsTagTest {
    @Test
    fun id3UsltAndSyltAndVorbisAndMp4() {
        assertNull(lyricsTextFromBytes(byteArrayOf()))
        assertNull(lyricsTextFromBytes("not-a-tag".encodeToByteArray()))

        val uslt = lyricsTextFromBytes(id3(frame("USLT", usltBody(3, "Hello"))))
        assertEquals("Hello", uslt)

        val timed = lyricsTextFromBytes(id3(frame("SYLT", syltBody("Hi", 1_500))))!!
        val parsed = parseLrc(timed)!!
        assertTrue(parsed.synced)
        assertEquals(1_500L, parsed.lines.single().timeMs)
        assertEquals("Hi", parsed.lines.single().text)

        val framesOnly = id3(
            frame("SYLT", syltBody("Skip", 1_000, format = 1)),
            frame("USLT", usltBody(3, "Plain")),
        )
        assertEquals("Plain", lyricsTextFromBytes(framesOnly))

        val persian = lyricsTextFromBytes(id3(frame("USLT", usltUtf16("سلام"))))
        assertEquals("سلام", persian)

        assertEquals("Synced", lyricsTextFromBytes(vorbis("LYRICS", "Synced")))
        assertEquals(
            "Synced",
            lyricsTextFromBytes(vorbis("UNSYNCEDLYRICS", "Plain") + vorbis("LYRICS", "Synced")),
        )
        assertEquals("Plain", lyricsTextFromBytes(vorbis("UNSYNCEDLYRICS", "Plain")))
        assertEquals("Hello", lyricsTextFromBytes("lyrics=Hello\n".encodeToByteArray()))

        val huge = byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0x7F) + "LYRICS=Hi".encodeToByteArray()
        assertEquals("Hi", lyricsTextFromBytes(huge))

        assertEquals("Cover", lyricsTextFromBytes(mp4Lyr("Cover")))

        val embedded = lyricsTextFromBytes(id3(frame("USLT", usltBody(3, "[00:01.00]Hi"))))!!
        assertEquals(1_000L, parseLrc(embedded)!!.lines.single().timeMs)
    }
}

private fun id3(vararg frames: ByteArray): ByteArray = id3Body(frames.fold(ByteArray(0)) { acc, next -> acc + next })

private fun id3Body(body: ByteArray): ByteArray =
    "ID3".encodeToByteArray() + byteArrayOf(3, 0, 0) + synchsafe(body.size) + body

private fun frame(id: String, data: ByteArray): ByteArray =
    id.encodeToByteArray() + be(data.size) + byteArrayOf(0, 0) + data

private fun usltBody(encoding: Int, text: String): ByteArray =
    byteArrayOf(encoding.toByte()) + "eng".encodeToByteArray() + byteArrayOf(0) + text.encodeToByteArray()

private fun usltUtf16(text: String): ByteArray =
    byteArrayOf(1) + "eng".encodeToByteArray() + byteArrayOf(0, 0) + utf16leBom(text)

private fun syltBody(text: String, timeMs: Int, format: Int = 2): ByteArray =
    byteArrayOf(3) + "eng".encodeToByteArray() + byteArrayOf(format.toByte(), 1, 0) +
        text.encodeToByteArray() + byteArrayOf(0) + be(timeMs)

private fun vorbis(key: String, value: String): ByteArray {
    val body = "$key=$value".encodeToByteArray()
    val length = body.size
    val prefix = byteArrayOf(
        length.toByte(),
        (length shr 8).toByte(),
        (length shr 16).toByte(),
        (length shr 24).toByte(),
    )
    return prefix + body
}

private fun mp4Lyr(text: String): ByteArray {
    val payload = text.encodeToByteArray()
    val dataBody = ByteArray(8 + payload.size)
    dataBody[3] = 1
    payload.copyInto(dataBody, destinationOffset = 8)
    val dataAtom = be(8 + dataBody.size) + "data".encodeToByteArray() + dataBody
    val type = byteArrayOf(0xA9.toByte(), 'l'.code.toByte(), 'y'.code.toByte(), 'r'.code.toByte())
    return be(8 + dataAtom.size) + type + dataAtom
}

private fun utf16leBom(text: String): ByteArray {
    val units = ArrayList<Byte>(2 + text.length * 2)
    units += 0xFF.toByte()
    units += 0xFE.toByte()
    for (char in text) {
        val value = char.code
        units += (value and 0xFF).toByte()
        units += ((value shr 8) and 0xFF).toByte()
    }
    return units.toByteArray()
}

private fun be(value: Int): ByteArray = byteArrayOf(
    (value shr 24).toByte(),
    (value shr 16).toByte(),
    (value shr 8).toByte(),
    value.toByte(),
)

private fun synchsafe(value: Int): ByteArray = byteArrayOf(
    ((value shr 21) and 0x7F).toByte(),
    ((value shr 14) and 0x7F).toByte(),
    ((value shr 7) and 0x7F).toByte(),
    (value and 0x7F).toByte(),
)
