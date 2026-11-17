// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.settings.settingsModule
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en-w480dp-h2000dp", application = Application::class)
class NowPlayingSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        runCatching { stopKoin() }
        startKoin { modules(settingsModule(RuntimeEnvironment.getApplication())) }
    }

    @After
    fun tearDown() {
        runCatching { stopKoin() }
    }

    @Test
    fun miniPlayerOpensTheSheetAndBackClosesIt() {
        compose.setContent {
            NavaTheme(settings = ThemeSettings(reduceMotion = true)) {
                SheetHarness()
            }
        }
        compose.onNodeWithTag("nava-mini-player").performClick()
        compose.onNodeWithTag("now-playing-sheet").assertIsDisplayed()
        compose.onNodeWithText("Lyrics").assertIsDisplayed()
        compose.onNodeWithText("Audio output").assertIsDisplayed()
        compose.onNodeWithText("Queue").assertIsDisplayed()
        compose.onNodeWithTag("now-playing-lyrics").assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag("now-playing-output").assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag("now-playing-queue").assertHeightIsAtLeast(48.dp)
        compose.activity.onBackPressedDispatcher.onBackPressed()
        compose.waitForIdle()
        compose.onNodeWithTag("now-playing-sheet").assertDoesNotExist()
        compose.onNodeWithTag("nava-mini-player").assertIsDisplayed()
    }

    @Test
    fun largeFontKeepsTheTitleAndControls() {
        compose.setContent {
            NavaTheme(settings = ThemeSettings(reduceMotion = true)) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale = 2f),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        NowPlayingScreen(
                            state = sheetTrack(),
                            onBack = {},
                            onToggle = {},
                            onPrevious = {},
                            onNext = {},
                            onSeek = {},
                            onShuffle = {},
                            onRepeat = {},
                            onJump = {},
                            onMove = { _, _ -> },
                            onRemove = {},
                            onRetry = {},
                            onFavorite = {},
                            onPlayNext = {},
                            onAddToQueue = {},
                            sleepActions = idleSleep(),
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("Night Drive", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Lyrics").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Audio output").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Queue").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Play").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun emptyLyricsStayBelowALongTitleWithArtwork() {
        val title = "A very long night drive title that must stay clear of the empty lyrics"
        showEmptyLyrics(sheetTrack().copy(title = title))
        compose.onNodeWithText(title, substring = true).assertIsDisplayed()
        compose.onNodeWithText("No lyrics found").assertIsDisplayed()
        compose.onNodeWithContentDescription("Album artwork").assertIsDisplayed()
        assertLyricsDoNotCoverTheHeading()
    }

    @Test
    fun emptyLyricsStayBelowALongTitleWithoutArtwork() {
        val title = "A very long night drive title that must stay clear of the empty lyrics"
        showEmptyLyrics(sheetTrack().copy(title = title, mediaStoreId = null))
        compose.onNodeWithText(title, substring = true).assertIsDisplayed()
        compose.onNodeWithText("No lyrics found").assertIsDisplayed()
        compose.onNodeWithContentDescription("Album artwork").assertDoesNotExist()
        assertLyricsDoNotCoverTheHeading()
    }

    @Test
    @Config(sdk = [30], qualifiers = "fa-rIR-w480dp-h2000dp", application = Application::class)
    fun emptyLyricsStayBelowALongPersianTitle() {
        val title = "یک عنوان خیلی طولانی برای این ترانه که نباید روی پیام خالی بیفتد"
        showEmptyLyrics(sheetTrack().copy(title = title, artist = "خواننده", mediaStoreId = null))
        compose.onNodeWithText("متن ترانه پیدا نشد").assertIsDisplayed()
        compose.onNodeWithText(title, substring = true).assertIsDisplayed()
        assertLyricsDoNotCoverTheHeading()
    }

    private fun showEmptyLyrics(state: NowPlayingUiState) {
        compose.setContent {
            NavaTheme(settings = ThemeSettings(reduceMotion = true)) {
                Box(Modifier.fillMaxSize()) {
                    NowPlayingScreen(
                        state = state,
                        lyrics = LyricsUiState(phase = LyricsPhase.Empty),
                        onBack = {},
                        onToggle = {},
                        onPrevious = {},
                        onNext = {},
                        onSeek = {},
                        onShuffle = {},
                        onRepeat = {},
                        onJump = {},
                        onMove = { _, _ -> },
                        onRemove = {},
                        onRetry = {},
                        onFavorite = {},
                        onPlayNext = {},
                        onAddToQueue = {},
                        sleepActions = idleSleep(),
                    )
                }
            }
        }
    }

    private fun assertLyricsDoNotCoverTheHeading() {
        val heading = compose.onNodeWithTag("lyrics-heading").fetchSemanticsNode().boundsInRoot
        val empty = compose.onNodeWithTag("lyrics-empty").fetchSemanticsNode().boundsInRoot
        assertTrue(empty.top >= heading.bottom)
    }
}

@Composable
private fun SheetHarness() {
    var open by remember { mutableStateOf(false) }
    val state = sheetTrack()
    Box(Modifier.fillMaxSize()) {
    AnimatedVisibility(visible = !open, enter = EnterTransition.None, exit = ExitTransition.None) {
        MiniPlayer(
            state = state,
            onOpen = { open = true },
            onToggle = {},
            onPrevious = {},
            onNext = {},
        )
    }
    AnimatedVisibility(visible = open, enter = EnterTransition.None, exit = ExitTransition.None) {
        NowPlayingScreen(
            state = state,
            onBack = { open = false },
            onToggle = {},
            onPrevious = {},
            onNext = {},
            onSeek = {},
            onShuffle = {},
            onRepeat = {},
            onJump = {},
            onMove = { _, _ -> },
            onRemove = {},
            onRetry = {},
            onFavorite = {},
            onPlayNext = {},
            onAddToQueue = {},
            sleepActions = idleSleep(),
        )
    }
    }
}

private fun sheetTrack() = NowPlayingUiState(
    hasTrack = true,
    title = "Night Drive",
    artist = "Nava",
    durationMs = 180_000,
    copyId = "ms:1",
    albumLibraryId = "album:1",
    artistLibraryId = "artist:1",
    mediaStoreId = 3L,
)

private fun idleSleep() = SleepTimerActions(
    startMinutes = {},
    startEndOfTrack = {},
    setFade = {},
    extend = {},
    cancel = {},
)
