// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.player.RepeatMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en-w360dp-h640dp", application = Application::class)
class QueueSheetHeaderTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun continuingSaveAndClearAreVisibleWithoutScrolling() {
        val queue = List(24) { index ->
            QueueItemUi(
                entryId = "e$index",
                index = index,
                copyId = "c$index",
                clusterKey = "c$index",
                source = FavoriteSource.Local,
                title = "Song $index",
                artist = "Ada",
                current = index == 0,
                userQueued = index != 0,
            )
        }
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(360.dp).height(640.dp)) {
                    QueueSheet(
                        state = NowPlayingUiState(
                            hasTrack = true,
                            title = "Song 0",
                            currentIndex = 0,
                            queue = queue,
                            contextLabel = "Ambient",
                            repeat = RepeatMode.Off,
                        ),
                        onClose = {},
                        onJump = {},
                        onMove = { _, _ -> },
                        onRemove = {},
                        onPlayNext = {},
                        onAddToQueue = {},
                        onShuffle = {},
                        onRepeat = {},
                        onAutoplay = {},
                        onStopAtEnd = {},
                        onSave = {},
                        onClear = {},
                    )
                }
            }
        }
        compose.onNodeWithText("Continuing from", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsDisplayed()
        compose.onNodeWithText("Clear").assertIsDisplayed()
    }
}
