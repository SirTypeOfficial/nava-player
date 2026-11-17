// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LibraryAudioSettingsTest {
    @Test
    fun replayGainUsesTagsPreampAndClippingLimit() {
        assertEquals(0f, replayGainDb(ReplayGainMode.Off, 3f, true, ReplayGainTags(trackGainDb = -4f)))
        assertEquals(0f, replayGainDb(ReplayGainMode.Track, 2f, true, ReplayGainTags()))
        assertNear(-3f, replayGainDb(ReplayGainMode.Track, 2f, true, ReplayGainTags(trackGainDb = -5f)))
        assertNear(
            -1f,
            replayGainDb(
                ReplayGainMode.Album,
                0f,
                true,
                ReplayGainTags(trackGainDb = -8f, albumGainDb = -1f),
            ),
        )
        assertNear(
            -8f,
            replayGainDb(ReplayGainMode.Album, 0f, false, ReplayGainTags(trackGainDb = -8f)),
        )
        val clipped = replayGainDb(
            ReplayGainMode.Track,
            0f,
            preventClipping = true,
            tags = ReplayGainTags(trackGainDb = 6f, trackPeak = 1f),
        )
        assertNear(0f, clipped)
        val kept = replayGainDb(
            ReplayGainMode.Track,
            0f,
            preventClipping = false,
            tags = ReplayGainTags(trackGainDb = 6f, trackPeak = 1f),
        )
        assertNear(6f, kept)
        assertEquals(1f, replayGainVolume(6f))
        assertTrue(abs(replayGainVolume(-6f) - 0.501187f) < 0.002f)
    }

    @Test
    fun scanFilterDropsShortAndExcludedFoldersWithoutTouchingDisk() {
        val disk = listOf("keep", "short", "excluded")
        val filter = LibraryScanFilter(
            minDuration = MinTrackDuration.Sec30,
            includeFolders = setOf("Music"),
            excludeFolders = setOf("Music/Skip"),
        )
        assertTrue(scanAccepts(30_000, "Music/Rock", filter))
        assertTrue(scanAccepts(30_000, "/storage/emulated/0/Music/Rock", filter))
        assertFalse(scanAccepts(29_999, "Music/Rock", filter))
        assertFalse(scanAccepts(60_000, "Podcasts", filter))
        assertFalse(scanAccepts(60_000, "Music/Skip/Live", filter))
        assertFalse(scanAccepts(60_000, "Music", LibraryScanFilter(excludeFolders = setOf("Music"), includeFolders = setOf("Music"))))
        assertTrue(scanAccepts(1_000, "Anywhere", LibraryScanFilter(minDuration = MinTrackDuration.Off)))
        assertTrue(scanAccepts(0, "Music/Rock", filter))
        val limited = LibraryScanFilter(includeFolders = setOf("Podcasts"))
        assertFalse(scanAccepts(60_000, "Music/Telegram", limited))
        assertTrue(scanAccepts(60_000, "Music/Telegram", limited, forceInclude = true))
        assertFalse(scanAccepts(1_000, "Music/Telegram", limited, forceInclude = true))
        assertFalse(
            scanAccepts(
                60_000,
                "Music/Telegram",
                LibraryScanFilter(excludeFolders = setOf("Music")),
                forceInclude = true,
            ),
        )
        assertEquals(listOf("keep", "short", "excluded"), disk)
    }

    @Test
    fun documentIdBecomesARelativeFolder() {
        assertEquals("Music/Albums", relativeFolderFromDocumentId("primary:Music/Albums"))
        assertEquals("Music", relativeFolderFromDocumentId("primary:Music"))
        assertNull(relativeFolderFromDocumentId("primary:"))
        assertEquals(listOf("night", "Day"), rememberSearchQuery(listOf("Night", "Day"), " night "))
        assertEquals(listOf("Day", "Night"), rememberSearchQuery(listOf("Night"), "Day"))
        assertEquals(listOf("Night"), rememberSearchQuery(listOf("Night"), "   "))
        assertEquals(listOf("café"), rememberSearchQuery(listOf("cafe"), "café"))
        assertEquals(listOf("only"), removeSearchQuery(listOf("only", "Gone"), "gone"))
        assertEquals(listOf("only"), removeSearchQuery(listOf("only", "café"), "cafe"))
        assertEquals(listOf("ALZ"), dropSearchPrefixesOfNewer(listOf("ALZ", "AL", "A")))
        assertEquals(listOf("A", "ALZ"), dropSearchPrefixesOfNewer(listOf("A", "ALZ")))
        assertEquals(listOf("Jazz night"), dropSearchPrefixesOfNewer(listOf("Jazz night", "Jazz")))
        assertEquals(listOf("ALZ"), searchHistoryForDisplay(listOf("ALZ", "AL", "A"), migrated = false))
        assertEquals(listOf("AL", "ALZ"), searchHistoryForDisplay(listOf("AL", "ALZ"), migrated = true))
        assertEquals(listOf("keep"), removeSearchQuery(listOf("keep"), " "))
        val capped = rememberSearchQuery((1..12).map { "q$it" }, "new")
        assertEquals(SEARCH_HISTORY_LIMIT, capped.size)
        assertEquals("new", capped.first())
        assertEquals(
            EqualizerCatalog(presets = listOf("Flat"), bandCount = 5),
            resolvedEqualizerCatalog(EqualizerCatalog(presets = listOf("Flat"), bandCount = 5), null),
        )
        assertEquals(
            EqualizerCatalog(presets = listOf("Live"), bandCount = 2),
            resolvedEqualizerCatalog(
                EqualizerCatalog(presets = listOf("Flat"), bandCount = 5),
                EqualizerCatalog(presets = listOf("Live"), bandCount = 2),
            ),
        )
        assertNull(resolvedEqualizerCatalog(EqualizerCatalog(), null))
    }
}

private fun assertNear(expected: Float, actual: Float) {
    assertTrue(abs(expected - actual) < 0.05f, "expected $expected actual $actual")
}
