// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.search

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.designsystem.NavaAnimationIntensity
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.navaMotion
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
        val keyboard = FakeKeyboard()
        compose.setContent {
            val songs = flowOf(PagingData.empty<io.github.sirtypeofficial.nava.model.LibraryRow>()).collectAsLazyPagingItems()
            NavaTheme {
                CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                    SearchScreen(
                        state = SearchUiState(query = query),
                        songs = songs,
                        focusRequest = focus,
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
                        onDismiss = {},
                    )
                }
            }
        }
        compose.onNodeWithTag("search-field").assertIsFocused()
        assertTrue(keyboard.shown >= 1)
        compose.onNodeWithTag("search-field").performTextInput("ALZ")
        compose.onNodeWithTag("search-field").performImeAction()
        assertEquals(1, submitted)
        assertEquals("ALZ", query)
        compose.onNodeWithTag("search-field").assertIsNotFocused()
        assertTrue(keyboard.hidden >= 1)
        val shownAfterSubmit = keyboard.shown
        compose.onNodeWithTag("search-field").performClick()
        compose.onNodeWithTag("search-field").assertIsFocused()
        assertTrue(keyboard.shown > shownAfterSubmit)
        focus = 1
        compose.waitForIdle()
        compose.onNodeWithTag("search-field").assertIsFocused()
    }

    @Test
    fun reducedMotionAndOffIntensityShowTheOverlayImmediately() {
        assertEquals(0, searchOverlayDurationMs(navaMotion(reduceMotion = true)))
        assertEquals(0, searchOverlayDurationMs(navaMotion(intensity = NavaAnimationIntensity.OFF)))
        assertTrue(searchOverlayDurationMs(navaMotion()) > 0)
    }

    @Test
    fun playingASongLeavesTheOverlayOpen() {
        assertFalse(searchHitClosesOverlay(SearchHit.Song))
        assertTrue(searchHitClosesOverlay(SearchHit.Album))
        assertTrue(searchHitClosesOverlay(SearchHit.Artist))
    }
}

private class FakeKeyboard : SoftwareKeyboardController {
    var shown = 0
    var hidden = 0

    override fun show() {
        shown++
    }

    override fun hide() {
        hidden++
    }
}
