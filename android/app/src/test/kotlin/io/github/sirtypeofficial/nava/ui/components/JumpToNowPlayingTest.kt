// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class JumpToNowPlayingTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun buttonLabelIsJumpToNowPlayingWhenTheSongIsOffScreen() {
        compose.setContent {
            val listState = rememberLazyListState()
            MaterialTheme {
                Box(Modifier.width(400.dp).height(80.dp)) {
                    LazyColumn(state = listState, modifier = Modifier.height(80.dp)) {
                        items(12) { index ->
                            Text("Song $index", modifier = Modifier.height(80.dp))
                        }
                    }
                    JumpToNowPlayingButton(
                        listState = listState,
                        targetIndex = 8,
                        itemCount = { 12 },
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("Jump to now playing").assertIsDisplayed()
    }

    @Test
    fun buttonHidesWhenThePlayingRowIsVisible() {
        compose.setContent {
            val listState = rememberLazyListState()
            MaterialTheme {
                Box(Modifier.width(400.dp).height(400.dp)) {
                    LazyColumn(state = listState, modifier = Modifier.height(400.dp)) {
                        items(3) { index ->
                            Text("Song $index", modifier = Modifier.height(40.dp))
                        }
                    }
                    JumpToNowPlayingButton(
                        listState = listState,
                        targetIndex = 0,
                        itemCount = { 3 },
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("Jump to now playing").assertDoesNotExist()
    }

    @Test
    fun highlightedSongRowIsSelected() {
        compose.setContent {
            MaterialTheme {
                Column {
                    TrackRow(
                        title = "2 Eta",
                        artist = "Unknown artist",
                        durationMs = 43_000,
                        onClick = {},
                        selected = true,
                    )
                    TrackRow(
                        title = "10 Theta",
                        artist = "Unknown artist",
                        durationMs = 45_000,
                        onClick = {},
                        selected = false,
                    )
                }
            }
        }
        val highlighted = compose.onNodeWithText("2 Eta", substring = true)
        highlighted.assertIsSelected()
        // UiAutomator reads AccessibilityNodeInfo.isSelected, which Compose sets only for Role.Tab.
        assertEquals(
            Role.Tab,
            highlighted.fetchSemanticsNode().config[SemanticsProperties.Role],
        )
        val neighbour = compose.onNodeWithText("10 Theta", substring = true)
        neighbour.assertIsNotSelected()
        assertEquals(
            Role.Button,
            neighbour.fetchSemanticsNode().config[SemanticsProperties.Role],
        )
    }

    @Test
    fun jumpButtonSitsFullyInsideTheHostInLtrAndRtl() {
        // createAndroidComposeRule allows setContent once per activity.
        val direction = mutableStateOf(LayoutDirection.Ltr)
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction.value) {
                val listState = rememberLazyListState()
                MaterialTheme {
                    Box(
                        Modifier
                            .width(360.dp)
                            .height(280.dp)
                            .testTag("jump-host"),
                    ) {
                        LazyColumn(state = listState, modifier = Modifier.height(280.dp)) {
                            items(12) { index ->
                                Text("Song $index", modifier = Modifier.height(80.dp))
                            }
                        }
                        JumpToNowPlayingButton(
                            listState = listState,
                            targetIndex = 8,
                            itemCount = { 12 },
                            modifier = Modifier.align(Alignment.BottomEnd),
                        )
                    }
                }
            }
        }
        assertJumpButtonInset(direction.value)
        direction.value = LayoutDirection.Rtl
        compose.waitForIdle()
        assertJumpButtonInset(direction.value)
    }

    private fun assertJumpButtonInset(direction: LayoutDirection) {
        val host = compose.onNodeWithTag("jump-host").fetchSemanticsNode().boundsInRoot
        val button = compose.onNodeWithContentDescription("Jump to now playing").fetchSemanticsNode().boundsInRoot
        val minTouch = with(compose.density) { 48.dp.toPx() }
        val inset = with(compose.density) { 8.dp.toPx() }
        assertTrue(button.right <= host.right - inset)
        assertTrue(button.left >= host.left)
        assertTrue(button.bottom <= host.bottom - inset)
        assertTrue(button.height >= minTouch - 1f)
        assertTrue(button.width >= minTouch - 1f)
        if (direction == LayoutDirection.Rtl) {
            assertTrue(button.left >= host.left + inset)
        } else {
            assertTrue(button.right <= host.right - inset)
        }
    }
}
