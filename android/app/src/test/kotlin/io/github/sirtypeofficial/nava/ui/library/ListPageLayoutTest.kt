// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.ArtistId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.components.ROW_ARTWORK_PLACEHOLDER_TAG
import io.github.sirtypeofficial.nava.ui.components.ROW_ARTWORK_TAG
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en-w400dp-h800dp", application = Application::class)
class ListPageLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUp() {
        runCatching { stopKoin() }
        startKoin {
            modules(module { single<SettingsRepository> { FakeSettings() } })
        }
    }

    @After
    fun tearDown() {
        runCatching { stopKoin() }
    }

    @Test
    fun albumsAreStackedRowsWithArtAndAScroller() {
        compose.setContent {
            val albums = flowOf(
                PagingData.from(
                    listOf(
                        Album(AlbumId("a"), "Able", "Ada", null, null, 3, mediaStoreAlbumId = 11L),
                        Album(AlbumId("b"), "Baker", "Ada", null, null, 2, mediaStoreAlbumId = 12L),
                        Album(AlbumId("c"), "\u0634\u0628", "Ada", null, null, 1, mediaStoreAlbumId = 13L),
                    ),
                ),
            ).collectAsLazyPagingItems()
            NavaTheme {
                LibrarySectionScreen(
                    section = LibrarySection.Albums,
                    onBack = {},
                    onOpenSongs = {},
                    state = LibraryUiState(access = AccessState.Ready, loading = false),
                    songs = flowOf(PagingData.empty<LibraryRow>()).collectAsLazyPagingItems(),
                    albums = albums,
                    artists = flowOf(PagingData.empty<Artist>()).collectAsLazyPagingItems(),
                    onPlay = {},
                    onPlayNext = {},
                    onAddToQueue = {},
                    onPlayAll = {},
                    onSort = {},
                    onFolderSort = {},
                    onTelegramOnly = {},
                    onHideFolder = { _, _ -> },
                    folders = flowOf(PagingData.empty<LibraryFolder>()).collectAsLazyPagingItems(),
                    onFolder = {},
                    onHiddenItems = {},
                    onAlbum = {},
                    onArtist = {},
                    playlistContent = { _, _, _ -> },
                    onGrant = {},
                    onRetry = {},
                    onRescan = {},
                    onCancelScan = {},
                    foundSongs = emptyFlow(),
                    onSettings = {},
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("list_page").assertIsDisplayed()
        compose.onNodeWithTag("alphabet_scroller", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("alphabet_\u0634", useUnmergedTree = true).assertExists()
        val able = compose.onNodeWithText("Able", substring = true, useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val baker = compose.onNodeWithText("Baker", substring = true, useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue(able.bottom <= baker.top + 1f)
        assertTrue(abs(able.left - baker.left) < 8f)
        assertTrue(compose.onAllNodesWithTag(ROW_ARTWORK_TAG, useUnmergedTree = true).fetchSemanticsNodes().size >= 3)
    }

    @Test
    fun artistsUseTheScrollerAndAPlaceholderWhenArtIsMissing() {
        compose.setContent {
            val artists = flowOf(
                PagingData.from(
                    listOf(
                        Artist(ArtistId("a"), "Adele", 1, 4),
                        Artist(ArtistId("b"), "Baker", 1, 2),
                    ),
                ),
            ).collectAsLazyPagingItems()
            NavaTheme {
                LibrarySectionScreen(
                    section = LibrarySection.Artists,
                    onBack = {},
                    onOpenSongs = {},
                    state = LibraryUiState(access = AccessState.Ready, loading = false),
                    songs = flowOf(PagingData.empty<LibraryRow>()).collectAsLazyPagingItems(),
                    albums = flowOf(PagingData.empty<Album>()).collectAsLazyPagingItems(),
                    artists = artists,
                    onPlay = {},
                    onPlayNext = {},
                    onAddToQueue = {},
                    onPlayAll = {},
                    onSort = {},
                    onFolderSort = {},
                    onTelegramOnly = {},
                    onHideFolder = { _, _ -> },
                    folders = flowOf(PagingData.empty<LibraryFolder>()).collectAsLazyPagingItems(),
                    onFolder = {},
                    onHiddenItems = {},
                    onAlbum = {},
                    onArtist = {},
                    playlistContent = { _, _, _ -> },
                    onGrant = {},
                    onRetry = {},
                    onRescan = {},
                    onCancelScan = {},
                    foundSongs = emptyFlow(),
                    onSettings = {},
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Adele", substring = true, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("alphabet_scroller", useUnmergedTree = true).assertExists()
        assertTrue(
            compose.onAllNodesWithTag(ROW_ARTWORK_PLACEHOLDER_TAG, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
    }
}
