// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.library.PinnedFolder
import io.github.sirtypeofficial.nava.library.PinnedFolderKind
import io.github.sirtypeofficial.nava.library.PinnedFolderRepository
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.LibraryRow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class LibraryFoldersPagingTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUp() {
        runCatching { stopKoin() }
        startKoin {
            modules(
                module {
                    single<PinnedFolderRepository> {
                        object : PinnedFolderRepository {
                            override fun observe() = flowOf(emptyList<PinnedFolder>())
                            override fun observeShown() = flowOf(emptyList<PinnedFolder>())
                            override suspend fun pin(key: String, kind: PinnedFolderKind, displayName: String) = Unit
                            override suspend fun unpin(key: String) = Unit
                            override suspend fun reorder(orderedKeys: List<String>) = Unit
                            override suspend fun isPinned(key: String) = false
                        }
                    }
                },
            )
        }
    }

    @After
    fun tearDown() {
        runCatching { stopKoin() }
    }

    @Test
    fun foldersTabShowsAPagedFolder() {
        compose.setContent {
            val songs = flowOf(PagingData.empty<LibraryRow>()).collectAsLazyPagingItems()
            val albums = flowOf(PagingData.empty<Album>()).collectAsLazyPagingItems()
            val artists = flowOf(PagingData.empty<Artist>()).collectAsLazyPagingItems()
            val folders = flowOf(
                PagingData.from(
                    listOf(
                        LibraryFolder(
                            path = "/Music/Night",
                            name = "Night Drive",
                            songCount = 2,
                            newestAddedMs = 1L,
                            covers = emptyList(),
                        ),
                    ),
                ),
            ).collectAsLazyPagingItems()
            NavaTheme {
                LibraryScreen(
                    state = LibraryUiState(
                        access = AccessState.Ready,
                        tab = LibraryTab.Folders,
                        loading = false,
                    ),
                    songs = songs,
                    albums = albums,
                    artists = artists,
                    onTab = {},
                    onPlay = {},
                    onPlayNext = {},
                    onAddToQueue = {},
                    onPlayAll = {},
                    onSort = {},
                    onFolderSort = {},
                    onTelegramOnly = {},
                    onHideFolder = { _, _ -> },
                    folders = folders,
                    onFolder = {},
                    onHiddenItems = {},
                    onAlbum = {},
                    onArtist = {},
                    playlistContent = {},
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
        compose.onNodeWithText("Night Drive", substring = true).assertIsDisplayed()
    }
}
