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
 * Pre-written acceptance test for 0.8.5 item r6c (owner backlog #6). Agents must not edit.
 * Library shows a "Recently picked" row (songs picked in Search) right after Most played and before Playlists.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en-w411dp-h891dp", application = Application::class)
class LibraryHomeRecentlyPickedTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun recentlyPickedRowShowsItsCountAndOpensItsList() {
        val opened = mutableListOf<String>()
        compose.setContent {
            NavaTheme {
                LibraryHomeScreen(
                    counts = LibraryHomeCounts(liked = 1, recentlyPlayed = 3, recentlyAdded = 9, mostPlayed = 2, recentlyPicked = 7),
                    needsPermission = false,
                    scanning = false,
                    onGrant = {},
                    onLiked = {},
                    onPlaylists = { opened += "playlists" },
                    onArtists = {},
                    onAlbums = {},
                    onSongs = {},
                    onFolders = {},
                    onTelegram = {},
                    onRecentlyPlayed = { opened += "recently_played" },
                    onMostPlayed = { opened += "most_played" },
                    onRecentlyPicked = { opened += "recently_picked" },
                    onSettings = {},
                )
            }
        }
        val tag = "library_section_recently_picked"
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
        compose.onNode(hasTestTag(tag) and hasText("Recently picked") and hasText("7")).assertIsDisplayed()
        compose.onNodeWithTag(tag).performClick()
        assertEquals(listOf("recently_picked"), opened)
    }

    @Test
    fun recentlyPickedSitsAfterMostPlayedAndBeforePlaylists() {
        compose.setContent {
            NavaTheme {
                LibraryHomeScreen(
                    counts = LibraryHomeCounts(liked = 1, recentlyPlayed = 3, recentlyAdded = 9, mostPlayed = 2, recentlyPicked = 4),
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
            "library_section_recently_played",
            "library_section_most_played",
            "library_section_recently_picked",
            "library_section_playlists",
        )
        val tops = order.map { tag -> compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top }
        assertEquals("rows out of order: ${order.zip(tops)}", tops.sorted(), tops)
        assertEquals(tops.size, tops.distinct().size)
    }

    @Test
    fun countDefaultsToZero() {
        assertEquals(0, LibraryHomeCounts().recentlyPicked)
    }
}
