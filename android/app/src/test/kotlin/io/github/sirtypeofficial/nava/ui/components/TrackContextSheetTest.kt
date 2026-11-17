// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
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
}
