// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import io.github.sirtypeofficial.nava.settings.StoredLyrics
import io.github.sirtypeofficial.nava.settings.StoredLyricsKind
import io.github.sirtypeofficial.nava.settings.decodeStoredLyrics
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileLyricsCacheTest {
    @Test
    fun roundTripAndACorruptFileIsAMiss() {
        val directory = Files.createTempDirectory("nava-lyrics").toFile()
        try {
            val cache = FileLyricsCache(directory)
            val stored = StoredLyrics(StoredLyricsKind.Miss, 42L, "")
            cache.write("abc", stored)
            assertEquals(stored, cache.read("abc"))
            assertNull(cache.read("missing"))
            File(directory, "abc").writeText("nope", Charsets.UTF_8)
            assertNull(cache.read("abc"))
            val text = StoredLyrics(StoredLyricsKind.Text, 7L, "line\n2")
            cache.write("def", text)
            assertEquals(text, decodeStoredLyrics(File(directory, "def").readText(Charsets.UTF_8)))
        } finally {
            directory.deleteRecursively()
        }
    }
}
