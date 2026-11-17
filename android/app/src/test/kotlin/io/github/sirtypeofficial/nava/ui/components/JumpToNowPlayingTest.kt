// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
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
}
