// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.home

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.library.HomeItem
import io.github.sirtypeofficial.nava.library.HomeShelf
import io.github.sirtypeofficial.nava.library.HomeShelfKind
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pre-written acceptance test for item u1 (0.8.4). Owner decision: a song with no artist shows an EMPTY subtitle
 * on Home cards, never "Unknown artist". Agents must not edit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en-w600dp-h2000dp", application = Application::class)
class HomeEmptyArtistTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun songWithoutArtistHasAnEmptySubtitle() {
        compose.setContent {
            NavaTheme(settings = ThemeSettings(reduceMotion = true)) {
                HomeScreen(
                    state = HomeUiState(
                        loading = false,
                        shelves = listOf(
                            HomeShelf(
                                HomeShelfKind.NewFromTelegram,
                                "new-telegram",
                                listOf(
                                    HomeItem.Track(
                                        key = "track:a",
                                        copyId = "a",
                                        clusterKey = "a",
                                        title = "Nameless",
                                        subtitle = "",
                                        mediaStoreAlbumId = null,
                                        telegram = true,
                                    ),
                                ),
                            ),
                        ),
                    ),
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
        compose.onNodeWithText("Nameless", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Unknown artist", substring = true).assertDoesNotExist()
    }
}
