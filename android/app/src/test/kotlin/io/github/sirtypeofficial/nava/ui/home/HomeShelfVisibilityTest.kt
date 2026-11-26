// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.home

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import io.github.sirtypeofficial.nava.ui.components.ROW_ARTWORK_PLACEHOLDER_TAG
import io.github.sirtypeofficial.nava.ui.components.ROW_ARTWORK_TAG
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.library.HomeItem
import io.github.sirtypeofficial.nava.library.HomeShelf
import io.github.sirtypeofficial.nava.library.HomeShelfKind
import io.github.sirtypeofficial.nava.library.PinnedFolderKind
import io.github.sirtypeofficial.nava.ui.library.FolderTreeRow
import io.github.sirtypeofficial.nava.ui.library.LibraryFolder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en-w600dp-h2000dp", application = Application::class)
class HomeShelfVisibilityTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun emptyLibraryShowsOnboardingAndHidesShelves() {
        show(HomeUiState(loading = false))
        compose.onNodeWithTag("home_onboarding").assertIsDisplayed()
        compose.onNodeWithTag("home_shelf_continue").assertDoesNotExist()
        compose.onNodeWithTag("home_shelf_pinned").assertDoesNotExist()
        compose.onNodeWithText("New from Telegram").assertDoesNotExist()
        compose.onNodeWithText("Recently played").assertDoesNotExist()
    }

    @Test
    fun shelvesAppearOnlyWhenTheyHaveDataAndPinnedFollowsContinue() {
        show(
            HomeUiState(
                loading = false,
                shelves = listOf(
                    HomeShelf(
                        HomeShelfKind.ContinueListening,
                        "continue",
                        listOf(
                            HomeItem.Resume(
                                key = "continue",
                                title = "Night",
                                subtitle = "Ada",
                                copyIds = listOf("a"),
                                startIndex = 0,
                                mediaStoreAlbumId = null,
                            ),
                        ),
                    ),
                    HomeShelf(
                        HomeShelfKind.PinnedFolders,
                        "pinned-folders",
                        listOf(
                            HomeItem.Folder(
                                key = "pin:Music",
                                folderKey = "Music",
                                kind = PinnedFolderKind.Local,
                                title = "Music",
                                albumIds = emptyList(),
                                songCount = 4,
                                parentPath = "Songs",
                            ),
                        ),
                    ),
                ),
            ),
        )
        compose.onNodeWithTag("home_onboarding").assertDoesNotExist()
        compose.onNodeWithTag("home_shelf_continue").assertIsDisplayed()
        compose.onNodeWithTag("home_shelf_pinned").assertIsDisplayed()
        compose.onNodeWithContentDescription("Continue listening, Night").assertIsDisplayed()
        compose.onNodeWithContentDescription("Play Music").assertIsDisplayed()
        compose.onNodeWithContentDescription("Shuffle Music").assertIsDisplayed()
        compose.onNodeWithText("4 songs").assertIsDisplayed()
        compose.onNodeWithText("New from Telegram").assertDoesNotExist()
    }

    @Test
    fun continueListeningHidesWhilePlaying() {
        show(continueState(playing = true, copyIds = listOf("a"), mediaStoreId = 15L))
        compose.onNodeWithTag("home_shelf_continue").assertDoesNotExist()
        compose.onNodeWithTag("home_shelf_pinned").assertIsDisplayed()
    }

    @Test
    fun continueListeningHidesWhenTheSongIsGone() {
        show(continueState(playing = false, copyIds = emptyList(), mediaStoreId = 15L))
        compose.onNodeWithTag("home_shelf_continue").assertDoesNotExist()
    }

    @Test
    fun continueListeningShowsTheSongsArtOnlyWhileIdle() {
        show(continueState(playing = false, copyIds = listOf("a"), mediaStoreId = 15L))
        compose.onNodeWithTag("home_shelf_continue").assertIsDisplayed()
        compose.onNodeWithContentDescription("Continue listening, Night").assertIsDisplayed()
        compose.onNodeWithTag(ROW_ARTWORK_TAG, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(ROW_ARTWORK_PLACEHOLDER_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun recentlyPlayedUsesACompactRow() {
        show(
            HomeUiState(
                loading = false,
                shelves = listOf(
                    HomeShelf(
                        HomeShelfKind.RecentlyPlayed,
                        "recently-played",
                        listOf(trackItem("late", "Late")),
                    ),
                    HomeShelf(
                        HomeShelfKind.MostPlayed,
                        "most-played",
                        listOf(trackItem("often", "Often")),
                    ),
                ),
            ),
        )
        compose.onAllNodesWithTag("home_compact_track").assertCountEquals(1)
        compose.onNodeWithTag("home_compact_track").assertIsDisplayed()
        compose.onNodeWithTag("home_shelf_most-played").assertIsDisplayed()
        compose.onNodeWithText("Often", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test
    fun pinnedShelfIsHiddenWhenNothingIsPinned() {
        show(
            HomeUiState(
                loading = false,
                shelves = listOf(
                    HomeShelf(
                        HomeShelfKind.ContinueListening,
                        "continue",
                        listOf(
                            HomeItem.Resume(
                                key = "continue",
                                title = "Solo",
                                subtitle = "Ada",
                                copyIds = listOf("a"),
                                startIndex = 0,
                                mediaStoreAlbumId = null,
                            ),
                        ),
                    ),
                ),
            ),
        )
        compose.onNodeWithTag("home_shelf_continue").assertIsDisplayed()
        compose.onNodeWithTag("home_shelf_pinned").assertDoesNotExist()
    }

    @Test
    fun newFromTelegramIsASeparateShelf() {
        show(
            HomeUiState(
                loading = false,
                shelves = listOf(
                    HomeShelf(
                        HomeShelfKind.NewFromTelegram,
                        "new-telegram",
                        listOf(
                            HomeItem.Track(
                                key = "track:tg",
                                copyId = "tg",
                                clusterKey = "tg",
                                title = "From chat",
                                subtitle = "Ada",
                                mediaStoreAlbumId = null,
                                telegram = true,
                            ),
                        ),
                    ),
                ),
            ),
        )
        compose.onNodeWithText("New from Telegram").assertIsDisplayed()
        compose.onNodeWithText("From chat", substring = true).assertIsDisplayed()
    }

    @Test
    fun twoMusicFoldersShowDifferentParents() {
        compose.setContent {
            NavaTheme(settings = ThemeSettings(reduceMotion = true)) {
                androidx.compose.foundation.layout.Column {
                    FolderTreeRow(
                        folder = LibraryFolder("SD card/Songs/Music", "Music", 2, 0, emptyList()),
                        parent = "SD card/Songs",
                        onOpen = {},
                        onPlay = {},
                        onShuffle = {},
                    )
                    FolderTreeRow(
                        folder = LibraryFolder("Telegram/Music", "Music", 3, 0, emptyList()),
                        parent = "Telegram",
                        onOpen = {},
                        onPlay = {},
                        onShuffle = {},
                    )
                }
            }
        }
        compose.onNodeWithTag("folder_parent_SD card/Songs/Music", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("folder_parent_Telegram/Music", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("SD card/Songs", substring = true, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Telegram", substring = true, useUnmergedTree = true).assertIsDisplayed()
        compose.onAllNodesWithContentDescription("Play Music").assertCountEquals(2)
        compose.onAllNodesWithContentDescription("Shuffle Music").assertCountEquals(2)
    }

    private fun continueState(playing: Boolean, copyIds: List<String>, mediaStoreId: Long?) = HomeUiState(
        loading = false,
        playing = playing,
        shelves = listOf(
            HomeShelf(
                HomeShelfKind.ContinueListening,
                "continue",
                listOf(
                    HomeItem.Resume(
                        key = "continue",
                        title = "Night",
                        subtitle = "Ada",
                        copyIds = copyIds,
                        startIndex = 0,
                        mediaStoreAlbumId = null,
                        mediaStoreId = mediaStoreId,
                    ),
                ),
            ),
            HomeShelf(
                HomeShelfKind.PinnedFolders,
                "pinned-folders",
                listOf(
                    HomeItem.Folder(
                        key = "pin:Music",
                        folderKey = "Music",
                        kind = PinnedFolderKind.Local,
                        title = "Music",
                        albumIds = emptyList(),
                        songCount = 4,
                        parentPath = "Songs",
                    ),
                ),
            ),
        ),
    )

    private fun trackItem(id: String, title: String) = HomeItem.Track(
        key = "track:$id",
        copyId = id,
        clusterKey = id,
        title = title,
        subtitle = "Ada",
        mediaStoreAlbumId = null,
        telegram = false,
    )

    private fun show(state: HomeUiState) {
        compose.setContent {
            NavaTheme(settings = ThemeSettings(reduceMotion = true)) {
                HomeScreen(
                    state = state,
                    onAlbum = {},
                    onPlaylist = {},
                    onSmartPlaylist = {},
                    onTelegram = {},
                    onSettings = {},
                    onScan = {},
                    onRetry = {},
                    onPlayTrack = { _, _ -> },
                    onPlayMix = {},
                    onPlayNext = {},
                    onAddToQueue = {},
                    onGrant = {},
                )
            }
        }
    }
}
