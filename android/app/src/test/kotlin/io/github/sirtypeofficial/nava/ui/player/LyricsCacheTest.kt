// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import io.github.sirtypeofficial.nava.settings.LyricLine
import io.github.sirtypeofficial.nava.settings.Lyrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsCacheTest {
    @Test
    fun missesAreStoredAndTheLeastRecentEntryDrops() {
        val cache = LyricsCache(2)
        val lyrics = Lyrics(listOf(LyricLine(1_000L, "Hello")), synced = true)
        cache.put("a", null)
        assertTrue(cache.lookup("a") is LyricsHit.Hit)
        assertEquals(null, (cache.lookup("a") as LyricsHit.Hit).lyrics)
        cache.put("b", lyrics)
        cache.lookup("a")
        cache.put("c", null)
        assertTrue(cache.lookup("b") is LyricsHit.Miss)
        assertEquals(null, (cache.lookup("a") as LyricsHit.Hit).lyrics)
        assertTrue(cache.lookup("c") is LyricsHit.Hit)
        cache.put("b", lyrics)
        assertEquals(lyrics, (cache.lookup("b") as LyricsHit.Hit).lyrics)
        assertTrue(cache.lookup("missing") is LyricsHit.Miss)
    }
}
