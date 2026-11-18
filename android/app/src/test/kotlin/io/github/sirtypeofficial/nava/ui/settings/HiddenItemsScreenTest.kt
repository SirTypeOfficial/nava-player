// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.sirtypeofficial.nava.library.HiddenItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class HiddenItemsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun hiddenSongIsListedAndUnhideRestoresIt() {
        var restored: String? = null
        compose.setContent {
            MaterialTheme {
                HiddenItemsScreen(
                    items = listOf(HiddenItem(1, "SONG", "ms:10", "10 Theta", 0)),
                    onBack = {},
                    onUnhide = { restored = it.label },
                    onUnhideAll = {},
                )
            }
        }
        compose.onNodeWithText("10 Theta").assertIsDisplayed()
        compose.onNodeWithText("Unhide").performClick()
        assertEquals("10 Theta", restored)
    }

    @Test
    fun musicFoldersRowShowsTheCountAndOpensTheList() {
        var opened = false
        compose.setContent {
            MaterialTheme {
                MusicFoldersScreen(
                    state = SettingsUiState(),
                    onBack = {},
                    onGrantTelegram = {},
                    onAddFolder = {},
                    onCycle = { _, _ -> },
                    hiddenCount = 1,
                    onOpenHidden = { opened = true },
                )
            }
        }
        compose.onNodeWithText("Hidden items").assertIsDisplayed()
        compose.onNodeWithText("1 hidden").assertIsDisplayed()
        compose.onNodeWithText("Hidden items").performClick()
        assertTrue(opened)
    }
}
