// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en-w480dp-h800dp", application = Application::class)
class QueueSwipeTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun queueRowAtRestHidesTheRemoveLabel() {
        showRow()
        compose.onNodeWithTag("queue-row-title").assertIsDisplayed()
        compose.onNodeWithTag("queue-remove-label").assertDoesNotExist()
        compose.onNodeWithTag("queue-remove-background").assertDoesNotExist()
    }

    @Test
    fun removeLabelShowsOnlyWhileSwipingAndDoesNotCoverTheTitle() {
        showRow()
        compose.onNodeWithTag("queue-row-title").performTouchInput {
            down(center)
            moveBy(Offset(-220f, 0f))
        }
        compose.onNodeWithTag("queue-remove-label").assertIsDisplayed()
        val title = compose.onNodeWithTag("queue-row-title").fetchSemanticsNode().boundsInRoot
        val label = compose.onNodeWithTag("queue-remove-label").fetchSemanticsNode().boundsInRoot
        val overlaps = title.left < label.right && title.right > label.left &&
            title.top < label.bottom && title.bottom > label.top
        assertFalse(overlaps)
        compose.onNodeWithTag("queue-row-title").assertIsDisplayed()
    }

    private fun showRow() {
        compose.setContent {
            NavaTheme(settings = ThemeSettings(reduceMotion = true)) {
                Box(Modifier.fillMaxWidth().height(72.dp)) {
                    QueueSwipeAway(rowKey = "row-1", onRemove = {}) {
                        Text(
                            text = "Night Drive",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .testTag("queue-row-title"),
                        )
                    }
                }
            }
        }
    }
}
