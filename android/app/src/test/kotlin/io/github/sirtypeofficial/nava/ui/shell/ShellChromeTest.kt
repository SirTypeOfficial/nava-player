// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import android.app.Application
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class ShellChromeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun pillShowsThreeDestinationsAndASearchButton() {
        compose.setContent {
            NavaTheme {
                ShellChrome(
                    selected = ShellTab.Home,
                    searchSelected = false,
                    onSelect = {},
                    onSearch = {},
                )
            }
        }
        compose.onNodeWithTag("shell-nav-pill").assertIsDisplayed()
        compose.onAllNodesWithTag("shell-tab").assertCountEquals(3)
        compose.onNodeWithText("Home").assertIsDisplayed()
        compose.onNodeWithText("Library").assertIsDisplayed()
        compose.onNodeWithText("Folders").assertIsDisplayed()
        compose.onNodeWithTag("shell-search").assertIsDisplayed()
        compose.onNodeWithContentDescription("Search").assertIsDisplayed()
    }
}