// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.designsystem.NavaDesignStyle
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.designsystem.navaGlass
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.ui.sampleRow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class SearchOverlayTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun scrimClosesWhileTheScreenUnderneathStays() {
        var open by mutableStateOf(true)
        var dismissed = 0
        compose.setContent {
            val songs = flowOf(PagingData.empty<LibraryRow>()).collectAsLazyPagingItems()
            NavaTheme(ThemeSettings(reduceMotion = true)) {
                Box(Modifier.fillMaxSize()) {
                    Text("Home stays")
                    SearchOverlayLayer(open = open, modifier = Modifier.fillMaxSize()) {
                        SearchScreen(
                            state = SearchUiState(),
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
                            onDismiss = {
                                dismissed++
                                open = false
                            },
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("Home stays").assertExists()
        compose.onNodeWithTag("search-scrim").performClick()
        compose.waitForIdle()
        assertEquals(1, dismissed)
        compose.onNodeWithText("Home stays").assertIsDisplayed()
        compose.onNodeWithTag("search-overlay").assertDoesNotExist()
    }

    @Test
    fun backClosesTheOverlay() {
        var dismissed = 0
        show(SearchUiState(), onDismiss = { dismissed++ })
        compose.activity.onBackPressedDispatcher.onBackPressed()
        compose.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun emptyQueryShowsHistoryAndAScrim() {
        show(SearchUiState(recent = listOf("older query")))
        compose.onNodeWithTag("search-scrim").assertIsDisplayed()
        compose.onNodeWithTag("search-results").assertDoesNotExist()
        compose.onNodeWithText("older query", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Recent searches").assertDoesNotExist()
    }

    @Test
    fun typingShowsAnOpaqueResultsPanel() {
        show(SearchUiState(query = "night", loading = true))
        compose.onNodeWithTag("search-results").assertIsDisplayed()
        compose.onNodeWithTag("search-scrim").assertDoesNotExist()
    }

    @Test
    fun suggestionsStopAtEight() {
        show(SearchUiState(recent = (1..10).map { "query $it" }))
        compose.onNodeWithTag("search-recent-7").assertExists()
        compose.onNodeWithTag("search-recent-8").assertDoesNotExist()
        compose.onNodeWithText("query 9", substring = true).assertDoesNotExist()
    }

    @Test
    fun albumClosesAndASongDoesNot() {
        var played = -1
        var opened: String? = null
        var dismissed = 0
        show(
            state = SearchUiState(
                query = "night",
                hasResult = true,
                albums = listOf(Album(AlbumId("al1"), "Night", "Ada", null, null, 1)),
                songCount = 1,
            ),
            songs = listOf(sampleRow("ms:1", "Alz")),
            onPlay = { played = it },
            onAlbum = { opened = it },
            onDismiss = { dismissed++ },
        )
        compose.onNodeWithText("Alz", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Alz", substring = true).performClick()
        assertEquals(0, played)
        assertEquals(0, dismissed)
        compose.onNodeWithText("Night", substring = true).performClick()
        assertEquals("al1", opened)
        assertEquals(1, dismissed)
    }

    @Test
    fun historyAndFieldKeepRtlText() {
        show(SearchUiState(recent = listOf("سپهر")), rtl = true)
        compose.onNodeWithTag("search-field").assertIsDisplayed()
        compose.onNodeWithText("سپهر", substring = true).assertIsDisplayed()
    }

    @Test
    fun liquidGlassBlursOnlyFromApi31() {
        val glass = navaGlass(NavaDesignStyle.LiquidGlass.defaultGlass, NavaDesignStyle.LiquidGlass)
        assertEquals(0f, searchBackdropBlur(NavaDesignStyle.ImmersiveAudio, 34, glass).value, 0.01f)
        assertEquals(0f, searchBackdropBlur(NavaDesignStyle.LiquidGlass, 30, glass).value, 0.01f)
        assertTrue(searchBackdropBlur(NavaDesignStyle.LiquidGlass, 31, glass).value > 0f)
    }

    private fun show(
        state: SearchUiState,
        songs: List<LibraryRow> = emptyList(),
        onDismiss: () -> Unit = {},
        onPlay: (Int) -> Unit = {},
        onAlbum: (String) -> Unit = {},
        rtl: Boolean = false,
    ) {
        compose.setContent {
            val paging = flowOf(PagingData.from(songs)).collectAsLazyPagingItems()
            val direction = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            NavaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    SearchScreen(
                        state = state,
                        songs = paging,
                        onQuery = {},
                        onSubmit = {},
                        onClear = {},
                        onPlay = onPlay,
                        onPlayNext = {},
                        onAddToQueue = {},
                        onRemoveRecent = {},
                        onClearRecent = {},
                        onAlbum = onAlbum,
                        onArtist = {},
                        onDismiss = onDismiss,
                    )
                }
            }
        }
        compose.waitForIdle()
    }
}
