// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import io.github.sirtypeofficial.nava.model.SourceKind
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalLyricsReaderTest {
    @Test
    fun sidecarBeatsTheFileHeadAndTelegramIsSkipped() {
        val dir = Files.createTempDirectory("nava-lyrics").toFile()
        try {
            val audio = File(dir, "a.b.mp3")
            audio.writeBytes(byteArrayOf(1))
            File(dir, "a.b.lrc").writeText("[00:01.00]Side")
            var reads = 0
            val reader = LocalLyricsReader { _, _ ->
                reads += 1
                "LYRICS=Embedded".encodeToByteArray()
            }
            val text = runBlocking { reader.read(SourceKind.MediaStore, "ms:external:1", audio.path) }
            assertEquals("[00:01.00]Side", text)
            assertEquals(0, reads)
            assertNull(runBlocking { reader.read(SourceKind.Telegram, "tg:device:1:2", audio.path) })
            assertEquals(0, reads)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun embeddedHeadIsUsedWhenTheSidecarIsMissingOrTooLarge() {
        val dir = Files.createTempDirectory("nava-lyrics").toFile()
        try {
            val audio = File(dir, "Song.flac")
            audio.writeBytes(byteArrayOf(1))
            val reader = LocalLyricsReader { _, _ -> "LYRICS=Embedded line\n".encodeToByteArray() }
            val text = runBlocking { reader.read(SourceKind.MediaStore, "ms:external:2", audio.path) }
            assertEquals("Embedded line", text)
            File(dir, "Song.lrc").writeBytes(ByteArray(262_145) { 'a'.code.toByte() })
            val fallback = runBlocking { reader.read(SourceKind.Saf, "saf:abc", audio.path) }
            assertEquals("Embedded line", fallback)
        } finally {
            dir.deleteRecursively()
        }
    }
}
