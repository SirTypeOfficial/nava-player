// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en-w480dp-h2000dp", application = Application::class)
class TrackContextSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun longPressOpensSheetAndEachActionIsLabelled() {
        var played = false
        compose.setContent {
            var open by remember { mutableStateOf(false) }
            NavaTheme {
                TrackRow(
                    title = "Night Drive",
                    artist = "Ada",
                    durationMs = 1_000,
                    onClick = {},
                    onLongClick = { open = true },
                )
                if (open) {
                    TrackContextSheet(
                        request = trackContextRequest(
                            title = "Night Drive",
                            artist = "Ada",
                            copyId = "c1",
                            kind = TrackRowKind.Local,
                            favorite = false,
                            onPlayNext = {},
                            onAddToQueue = {},
                            hasAlbum = true,
                            hasArtist = true,
                        ),
                        goToFolder = false,
                        onDismiss = { open = false },
                        onAction = { action ->
                            if (action == TrackContextAction.PlayNext) played = true
                        },
                    )
                }
            }
        }
        compose.onNode(hasText("Night Drive", substring = true) and hasClickAction())
            .performTouchInput { longClick() }
        compose.waitForIdle()
        listOf(
            "Play next",
            "Add to queue",
            "Add to playlist",
            "Favorite",
            "Go to album",
            "Go to artist",
            "Hide from library",
            "Share",
            "File info",
        ).forEach { label ->
            compose.onNodeWithText(label).assertIsDisplayed()
        }
        compose.onNodeWithText("Go to folder").assertDoesNotExist()
        compose.onNodeWithText("Move up").assertDoesNotExist()
        compose.onNodeWithText("Play next").performClick()
        compose.waitForIdle()
        assertTrue(played)
    }

    @Test
    @Config(sdk = [30], qualifiers = "en-w400dp-h720dp", application = Application::class)
    fun expandedSheetShowsActionsThatAHalfSheetWouldClip() {
        compose.setContent {
            NavaTheme {
                TrackContextSheet(
                    request = trackContextRequest(
                        title = "Night Drive",
                        artist = "Ada",
                        copyId = "c1",
                        kind = TrackRowKind.Local,
                        favorite = false,
                        onPlayNext = {},
                        onAddToQueue = {},
                        hasAlbum = true,
                        hasArtist = true,
                    ),
                    goToFolder = true,
                    onDismiss = {},
                    onAction = {},
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("File info").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Hide from library").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Share").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun hideDismissesTheSheetBeforeTheRepositoryReturns() {
        val library = FakeLibraryRepository()
        val release = CompletableDeferred<Unit>()
        library.beforeHideSong = { release.await() }
        val hideModel = TrackHideViewModel(library, FakePlayerController())
        val controller = TrackContextController()
        controller.open(
            trackContextRequest(
                title = "Night Drive",
                artist = "Ada",
                copyId = "c1",
                kind = TrackRowKind.Local,
                favorite = false,
                onPlayNext = {},
                onAddToQueue = {},
                mediaStoreId = 5L,
                hasAlbum = true,
                hasArtist = true,
            ),
        )
        val snackbar = SnackbarHostState()
        try {
            compose.setContent {
                NavaTheme {
                    CompositionLocalProvider(LocalAccessibilityManager provides null) {
                        Box(Modifier.fillMaxSize()) {
                            TrackContextHost(controller, hideModel, snackbar)
                            NavaSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
                        }
                    }
                }
            }
            compose.waitForIdle()
            compose.onNodeWithText("Hide from library").assertIsDisplayed()
            compose.mainClock.autoAdvance = false
            compose.onNodeWithText("Hide from library").performClick()
            var frames = 0
            while (snackbar.currentSnackbarData == null && frames < 40) {
                pump(16)
                frames++
            }
            pump(32)
            assertTrue(library.hiddenSnapshot().isEmpty())
            compose.onNodeWithText("Hide from library").assertDoesNotExist()
            compose.onNodeWithText("Hidden from the library").assertIsDisplayed()
        } finally {
            hideModel.viewModelScope.cancel()
            release.complete(Unit)
        }
    }

    private fun pump(ms: Long) {
        compose.mainClock.advanceTimeBy(ms)
        shadowOf(Looper.getMainLooper()).idle()
    }
}
