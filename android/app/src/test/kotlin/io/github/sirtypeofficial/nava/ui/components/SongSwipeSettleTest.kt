// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.settings.RowSwipeAction
import io.github.sirtypeofficial.nava.settings.RowSwipeSettings
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en-w480dp-h800dp", application = Application::class)
class SongSwipeSettleTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun likeSwipeShowsTheRevealWhileTheFingerIsDown() {
        showRow(reduceMotion = false) {}
        compose.onNodeWithContentDescription("Like").assertDoesNotExist()
        compose.onNodeWithTag("song-row").performTouchInput {
            down(centerLeft)
            moveBy(Offset(280f, 0f))
        }
        compose.onNodeWithContentDescription("Like").assertIsDisplayed()
        compose.onNodeWithTag("song-swipe-like-burst").assertDoesNotExist()
        compose.onNodeWithTag("song-swipe-reveal").assertIsDisplayed()
    }

    @Test
    fun likeSwipeSettlesBackToTheRowAfterRelease() {
        val actions = mutableListOf<RowSwipeAction>()
        showRow(reduceMotion = false) { actions += it }
        compose.onNodeWithTag("song-row").performTouchInput {
            down(centerLeft)
            moveBy(Offset(280f, 0f))
            up()
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Like").assertDoesNotExist()
        compose.onNodeWithTag("song-swipe-like-burst").assertDoesNotExist()
        compose.onNodeWithTag("song-swipe-reveal").assertDoesNotExist()
        assertEquals(listOf(RowSwipeAction.Like), actions)
    }

    @Test
    fun reduceMotionSkipsTheHeartAndStillLikes() {
        val actions = mutableListOf<RowSwipeAction>()
        showRow(reduceMotion = true) { actions += it }
        compose.onNodeWithTag("song-row").performTouchInput {
            down(centerLeft)
            moveBy(Offset(280f, 0f))
            up()
        }
        compose.waitForIdle()
        compose.onNodeWithTag("song-swipe-like-burst").assertDoesNotExist()
        compose.onNodeWithContentDescription("Like").assertDoesNotExist()
        compose.onNodeWithTag("song-swipe-reveal").assertDoesNotExist()
        assertEquals(listOf(RowSwipeAction.Like), actions)
    }

    private fun showRow(reduceMotion: Boolean, onAction: (RowSwipeAction) -> Unit) {
        compose.setContent {
            NavaTheme(settings = ThemeSettings(reduceMotion = reduceMotion)) {
                Box(Modifier.fillMaxSize()) {
                    SongSwipeBox(
                        settings = RowSwipeSettings(),
                        onAction = onAction,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Night Drive",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("song-row"),
                        )
                    }
                }
            }
        }
    }
}
