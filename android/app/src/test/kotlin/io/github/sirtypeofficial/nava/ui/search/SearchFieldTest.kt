// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.ui.shell.LocalSearchFocusRequest
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class SearchFieldTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun fieldIsFocusedAndImeSubmits() {
        var submitted = 0
        var query by mutableStateOf("")
        var focus by mutableIntStateOf(0)
        compose.setContent {
            val songs = flowOf(PagingData.empty<io.github.sirtypeofficial.nava.model.LibraryRow>()).collectAsLazyPagingItems()
            NavaTheme {
                CompositionLocalProvider(LocalSearchFocusRequest provides focus) {
                    SearchScreen(
                        state = SearchUiState(query = query),
                        songs = songs,
                        onQuery = { query = it },
                        onSubmit = { submitted++ },
                        onClear = { query = "" },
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
                    )
                }
            }
        }
        compose.onNodeWithTag("search-field").assertIsFocused()
        compose.onNodeWithTag("search-field").performTextInput("ALZ")
        compose.onNodeWithTag("search-field").performImeAction()
        assertEquals(1, submitted)
        assertEquals("ALZ", query)
        focus = 1
        compose.waitForIdle()
        compose.onNodeWithTag("search-field").assertIsFocused()
    }

    @Test
    fun backConsumesWhileTheFieldOrKeyboardIsUp() {
        assertTrue(searchBackConsumes(imeBottomPx = 120, fieldFocused = false))
        assertTrue(searchBackConsumes(imeBottomPx = 0, fieldFocused = true))
        assertFalse(searchBackConsumes(imeBottomPx = 0, fieldFocused = false))
    }
}
