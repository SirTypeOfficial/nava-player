// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import android.app.Application
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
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

/**
 * Idle Search shows submitted queries. Picked songs stay on the Library row
 * and are not drawn here. Browse tiles are gone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class RecentlyPickedTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun idleScreenShowsSubmittedQueriesNotPicksOrBrowse() {
        val opened = mutableListOf<String>()
        val removed = mutableListOf<String>()
        var cleared = 0
        var submitted = 0
        compose.setContent {
            val songs = flowOf(PagingData.empty<LibraryRow>()).collectAsLazyPagingItems()
            NavaTheme {
                SearchScreen(
                    state = SearchUiState(
                        recent = listOf("old typed query", "Nul\u0000Title"),
                        picks = listOf(PickedSong("ms:1", "Beta", "Bo")),
                    ),
                    songs = songs,
                    onQuery = { opened += it },
                    onSubmit = { submitted++ },
                    onClear = {},
                    onPlay = {},
                    onPlayNext = {},
                    onAddToQueue = {},
                    onRemoveRecent = { removed += it },
                    onClearRecent = { cleared++ },
                    onAlbum = {},
                    onArtist = {},
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("Recent searches").assertDoesNotExist()
        compose.onNodeWithContentDescription("Recent searches").assertExists()
        compose.onNodeWithText("old typed query", substring = true).assertIsDisplayed()
        assertEquals(0, compose.onAllNodesWithText("Recently picked").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("Browse").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("Beta").fetchSemanticsNodes().size)

        compose.onNodeWithTag("search-recent-0").performClick()
        assertEquals(listOf("old typed query"), opened)
        assertEquals(1, submitted)
        compose.onNodeWithTag("search-recent-remove-1").performClick()
        assertEquals(listOf("Nul\u0000Title"), removed)
        compose.onNodeWithTag("search-recent-clear").performClick()
        assertEquals(1, cleared)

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
