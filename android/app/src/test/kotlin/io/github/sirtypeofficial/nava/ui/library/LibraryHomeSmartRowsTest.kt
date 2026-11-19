// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pre-written acceptance test for item lib3 (three new Library rows, same row style, directly after the Liked Songs card
 * and above Playlists - owner decision). Agents must not edit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en-w411dp-h891dp", application = Application::class)
class LibraryHomeSmartRowsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun smartRowsShowCountsAndOpenTheirLists() {
        val opened = mutableListOf<String>()
        compose.setContent {
            NavaTheme {
                LibraryHomeScreen(
                    counts = LibraryHomeCounts(
                        liked = 4,
                        songs = 1200,
                        recentlyPlayed = 37,
                        recentlyAdded = 1000,
                        mostPlayed = 36,
                    ),
                    needsPermission = false,
                    scanning = false,
                    onGrant = {},
                    onLiked = { opened += "liked" },
                    onPlaylists = { opened += "playlists" },
                    onArtists = { opened += "artists" },
                    onAlbums = { opened += "albums" },
                    onSongs = { opened += "songs" },
                    onFolders = { opened += "folders" },
                    onTelegram = { opened += "telegram" },
                    onRecentlyPlayed = { opened += "recently_played" },
                    onRecentlyAdded = { opened += "recently_added" },
                    onMostPlayed = { opened += "most_played" },
                    onSettings = {},
                )
            }
        }
        listOf(
            Triple("library_section_recently_played", "Recently played", "37") to "recently_played",
            Triple("library_section_recently_added", "Recently added", "1000") to "recently_added",
            Triple("library_section_most_played", "Most played", "36") to "most_played",
        ).forEach { (row, name) ->
            val (tag, title, count) = row
            compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).assertIsDisplayed()
            compose.onNode(hasTestTag(tag) and hasText(title) and hasText(count)).assertIsDisplayed()
            compose.onNodeWithTag(tag).performClick()
            assertEquals(name, opened.last())
        }
        assertEquals(listOf("recently_played", "recently_added", "most_played"), opened)
    }

    @Test
    fun smartRowsSitBetweenLikedSongsAndPlaylists() {
        compose.setContent {
            NavaTheme {
                LibraryHomeScreen(
                    counts = LibraryHomeCounts(liked = 4, recentlyPlayed = 3, recentlyAdded = 9, mostPlayed = 2),
                    needsPermission = false,
                    scanning = false,
                    onGrant = {},
                    onLiked = {},
                    onPlaylists = {},
                    onArtists = {},
                    onAlbums = {},
                    onSongs = {},
                    onFolders = {},
                    onTelegram = {},
                    onRecentlyPlayed = {},
                    onSettings = {},
                )
            }
        }
        val order = listOf(
            "library_liked_songs",
            "library_section_recently_played",
            "library_section_recently_added",
            "library_section_most_played",
            "library_section_playlists",
        )
        val tops = order.map { tag -> compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top }
        assertEquals("rows out of order: ${order.zip(tops)}", tops.sorted(), tops)
        assertEquals(tops.size, tops.distinct().size)
    }

    @Test
    fun countsDefaultToZeroSoOlderCallersKeepCompiling() {
        val counts = LibraryHomeCounts()
        assertEquals(0, counts.recentlyAdded)
        assertEquals(0, counts.mostPlayed)
    }
}
