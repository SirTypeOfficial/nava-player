// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package io.github.sirtypeofficial.nava.ui.settings

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [30], qualifiers = "en-w360dp-h800dp", application = Application::class)
class SettingSegmentsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun addToQueueStaysOnOneLineAtPhoneWidth() {
        show(queueLabel = "Add to queue")
        val bounds = compose.onNodeWithText("Add to queue", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("wrapped or clipped: $bounds", bounds.height < 40.dp && bounds.width > 70.dp)
    }

    @Test
    fun persianAddToQueueStaysOnOneLineAtPhoneWidth() {
        show(queueLabel = "افزودن به صف")
        val bounds = compose.onNodeWithText("افزودن به صف", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("wrapped or clipped: $bounds", bounds.height < 40.dp && bounds.width > 48.dp)
    }

    @Test
    fun segmentClickSelectsThatOption() {
        var selected = "like"
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(360.dp)) {
                    SettingSegments(
                        title = "Swipe toward the start",
                        options = swipeOptions("Add to queue"),
                        selected = selected,
                        onSelect = { selected = it },
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("Swipe toward the start, Add to queue")
            .performScrollTo()
            .performClick()
        compose.waitForIdle()
        assertEquals("queue", selected)
    }

    private fun show(queueLabel: String) {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(360.dp)) {
                    SettingSegments(
                        title = "Swipe toward the start",
                        options = swipeOptions(queueLabel),
                        selected = "queue",
                        onSelect = {},
                    )
                }
            }
        }
    }

    private fun swipeOptions(queueLabel: String): List<Pair<String, String>> = listOf(
        "none" to "None",
        "like" to "Like",
        "queue" to queueLabel,
        "next" to "Play next",
        "hide" to "Hide",
    )
}
