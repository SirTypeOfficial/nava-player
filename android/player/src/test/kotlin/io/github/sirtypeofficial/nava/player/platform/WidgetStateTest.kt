// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetStateTest {
    @Test
    fun emptyPlaybackClearsTheSnapshot() {
        val state = mapWidgetState(
            WidgetPlayback("Song", "Ada", isPlaying = true, hasMedia = false, artworkKey = "content://art"),
        )
        assertEquals(WidgetState.Empty, state)
    }

    @Test
    fun titlesTruncateOnCodePointsAndBlankArtIsDropped() {
        val state = mapWidgetState(
            WidgetPlayback(
                title = "  Hello there friend  ",
                artist = "  Ada  ",
                isPlaying = true,
                hasMedia = true,
                artworkKey = "  ",
            ),
            maxChars = 5,
        )
        assertEquals("Hello…", state.title)
        assertEquals("Ada", state.artist)
        assertEquals("", widgetArtist("<unknown>", "<unknown>"))
        assertTrue(state.isPlaying)
        assertTrue(state.hasMedia)
        assertNull(state.artworkKey)
    }

    @Test
    fun truncationKeepsPersianLettersAndDoesNotSplitAnEmoji() {
        assertEquals("سلام", truncateWidgetText("سلام", 8))
        assertEquals("سل…", truncateWidgetText("سلام", 2))
        assertEquals("a\uD83C\uDFB5…", truncateWidgetText("a\uD83C\uDFB5b", 2))
        assertEquals("", truncateWidgetText("Song", 0))
    }

    @Test
    fun libraryTitleWinsAndTheMediaIdIsNotShown() {
        assertEquals("Song", widgetTitle("Song", "ms:1", "ms:1"))
        assertEquals("", widgetTitle(null, "ms:1", "ms:1"))
        assertEquals("Meta", widgetTitle(" ", "Meta", "ms:1"))
        assertEquals("Lib", widgetArtist("Lib", "Meta"))
        assertEquals("Ada", widgetArtist(null, " Ada "))
    }

    @Test
    fun albumArtKeySkipsMissingAlbums() {
        assertNull(albumArtKey(null))
        assertNull(albumArtKey(0L))
        assertEquals("content://media/external/audio/albumart/12", albumArtKey(12L))
    }

    @Test
    fun throttleDropsDuplicatesAndDelaysCosmeticChanges() {
        val paused = sample(playing = false)
        val playing = sample(playing = true)
        val renamed = paused.copy(title = "Other")
        assertTrue(shouldPushWidget(null, paused, elapsedSinceLastMs = 0))
        assertFalse(shouldPushWidget(paused, paused, elapsedSinceLastMs = 5_000))
        assertTrue(shouldPushWidget(paused, playing, elapsedSinceLastMs = 0))
        assertTrue(shouldPushWidget(paused, paused.copy(hasMedia = false), elapsedSinceLastMs = 0))
        assertFalse(shouldPushWidget(paused, renamed, elapsedSinceLastMs = 399))
        assertTrue(shouldPushWidget(paused, renamed, elapsedSinceLastMs = 400))
        assertTrue(shouldPushWidget(paused, paused, elapsedSinceLastMs = 0, force = true))
    }

    @Test
    fun sampleSizeShrinksOnlyWhenBothEdgesStayAboveTheTarget() {
        assertEquals(1, widgetSampleSize(0, 100))
        assertEquals(1, widgetSampleSize(100, 100, targetPx = 128))
        assertEquals(2, widgetSampleSize(1000, 500, targetPx = 128))
        assertEquals(8, widgetSampleSize(2000, 2000, targetPx = 128))
    }

    private fun sample(playing: Boolean) = WidgetState(
        title = "Song",
        artist = "Ada",
        isPlaying = playing,
        hasMedia = true,
        artworkKey = "content://art",
    )
}
