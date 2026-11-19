// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import android.app.Application
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.model.LibraryRow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Pre-written acceptance test for item s4. Agents must not edit this file. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class RecentlyPickedTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun idleScreenShowsPickedSongsInsteadOfQueryHistory() {
        val played = mutableListOf<Int>()
        val removed = mutableListOf<String>()
        var cleared = 0
        compose.setContent {
            val songs = flowOf(PagingData.empty<LibraryRow>()).collectAsLazyPagingItems()
            NavaTheme {
                SearchScreen(
                    state = SearchUiState(
                        recent = listOf("old typed query"),
                        picks = listOf(
                            PickedSong("ms:2", "Beta", "Bo"),
                            PickedSong("ms:1", "Alz", "Ana"),
                            PickedSong("ms:9", "Nul\u0000Title", "\u0000unknown"),
                        ),
                    ),
                    songs = songs,
                    onQuery = {},
                    onSubmit = {},
                    onClear = {},
                    onPlay = {},
                    onPlayNext = {},
                    onAddToQueue = {},
                    onRemoveRecent = {},
                    onClearRecent = {},
                    onAlbum = {},
                    onArtist = {},
                    onOpenArtists = {},
                    onOpenAlbums = {},
                    onOpenPlaylists = {},
                    onOpenFolders = {},
                    onOpenTelegram = {},
                    onPlayPick = { played += it },
                    onRemovePick = { removed += it },
                    onClearPicks = { cleared++ },
                )
            }
        }
        compose.onNodeWithText("Recently picked").assertIsDisplayed()
        assertEquals(0, compose.onAllNodesWithText("Recent searches").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("old typed query").fetchSemanticsNodes().size)

        compose.onNodeWithTag("search-pick-1").performClick()
        assertEquals(listOf(1), played)
        compose.onNodeWithTag("search-pick-remove-0").performClick()
        assertEquals(listOf("ms:2"), removed)
        compose.onNodeWithTag("search-picks-clear").performClick()
        assertEquals(1, cleared)

        // A hostile title must never put U+0000 into the accessibility tree (uiautomator crashes on it).
        val texts = compose.onRoot(useUnmergedTree = true).fetchSemanticsNode().let { root ->
            val out = mutableListOf<String>()
            fun walk(node: androidx.compose.ui.semantics.SemanticsNode) {
                node.config.getOrNull(SemanticsProperties.Text)?.forEach { out += it.text }
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.let { out += it }
                node.children.forEach(::walk)
            }
            walk(root)
            out
        }
        assertFalse(texts.any { '\u0000' in it })
    }
}
