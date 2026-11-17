// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import io.github.sirtypeofficial.nava.player.RepeatMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class QueuePillsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun fourPillsExposeOnAndOff() {
        compose.setContent {
            var shuffle by remember { mutableStateOf(true) }
            var repeat by remember { mutableStateOf(RepeatMode.Off) }
            var autoplay by remember { mutableStateOf(true) }
            var stopAtEnd by remember { mutableStateOf(false) }
            MaterialTheme {
                QueuePills(
                    shuffle = shuffle,
                    repeat = repeat,
                    autoplay = autoplay,
                    stopAtEnd = stopAtEnd,
                    onShuffle = { shuffle = it },
                    onRepeat = {
                        repeat = when (repeat) {
                            RepeatMode.Off -> RepeatMode.All
                            RepeatMode.All -> RepeatMode.One
                            RepeatMode.One -> RepeatMode.Off
                        }
                    },
                    onAutoplay = { autoplay = it },
                    onStopAtEnd = { stopAtEnd = it },
                )
            }
        }
        compose.onNodeWithTag("queue-pill-shuffle").assert(state("On"))
        compose.onNodeWithTag("queue-pill-repeat").assert(state("Off"))
        compose.onNodeWithTag("queue-pill-autoplay").assert(state("On"))
        compose.onNodeWithTag("queue-pill-stop").assert(state("Off"))
        compose.onNodeWithTag("queue-pill-shuffle").performClick()
        compose.onNodeWithTag("queue-pill-autoplay").performClick()
        compose.onNodeWithTag("queue-pill-stop").performClick()
        compose.onNodeWithTag("queue-pill-repeat").performClick()
        compose.onNodeWithTag("queue-pill-shuffle").assert(state("Off"))
        compose.onNodeWithTag("queue-pill-autoplay").assert(state("Off"))
        compose.onNodeWithTag("queue-pill-stop").assert(state("On"))
        compose.onNodeWithTag("queue-pill-repeat").assert(state("On"))
    }

    private fun state(value: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value)
}
