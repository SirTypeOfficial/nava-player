// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class LibraryHomeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun likedTileAndIconListOpenTheirDestinations() {
        val opened = mutableListOf<String>()
        compose.setContent {
            NavaTheme {
                LibraryHomeScreen(
                    counts = LibraryHomeCounts(
                        liked = 4,
                        playlists = 2,
                        artists = 3,
                        albums = 5,
                        songs = 9,
                        folders = 1,
                        telegram = 6,
                        recentlyPlayed = 7,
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
                    onRecentlyPlayed = { opened += "recent" },
                    onSettings = {},
                )
            }
        }
        compose.onNodeWithTag("library_pinned_folders_slot").assertExists()
        compose.onNodeWithText("Liked Songs").assertIsDisplayed()
        compose.onNodeWithText("4").assertIsDisplayed()
        compose.onNodeWithTag("library_liked_songs").performClick()
        listOf(
            "library_section_playlists" to "playlists",
            "library_section_artists" to "artists",
            "library_section_albums" to "albums",
            "library_section_songs" to "songs",
            "library_section_folders" to "folders",
            "library_section_telegram" to "telegram",
            "library_section_recent" to "recent",
        ).forEach { (tag, name) ->
            compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performClick()
            assertEquals(name, opened.last())
        }
        assertEquals(
            listOf("liked", "playlists", "artists", "albums", "songs", "folders", "telegram", "recent"),
            opened,
        )
    }
}
