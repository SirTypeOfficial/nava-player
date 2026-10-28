// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchBrowseTest {
    @Test
    fun genresAppearOnlyWhenTheLibraryHasThem() {
        val plain = searchBrowseTiles(hasGenres = false)
        assertFalse(plain.contains(SearchBrowse.Genres))
        assertEquals(
            listOf(
                SearchBrowse.Artists,
                SearchBrowse.Albums,
                SearchBrowse.Folders,
                SearchBrowse.Telegram,
                SearchBrowse.Playlists,
            ),
            plain,
        )
        val withGenres = searchBrowseTiles(hasGenres = true)
        assertEquals(SearchBrowse.Genres, withGenres[4])
        assertEquals(SearchBrowse.Playlists, withGenres.last())
    }

    @Test
    fun tileColorsStayInsideThePalette() {
        val swatches = listOf(0xFF112233.toInt(), 0xFF445566.toInt())
        assertEquals(swatches[0], browseTileColor(0, swatches))
        assertEquals(swatches[1], browseTileColor(1, swatches))
        assertEquals(swatches[0], browseTileColor(2, swatches))
    }

    @Test
    fun labelColorMeetsContrastOnLightAndDark() {
        assertTrue(labelIsBlack(0xFFFFFFFF.toInt()))
        assertTrue(labelIsBlack(0xFFFFF59D.toInt()))
        assertFalse(labelIsBlack(0xFF000000.toInt()))
        assertFalse(labelIsBlack(0xFF1B3A4B.toInt()))
    }
}
