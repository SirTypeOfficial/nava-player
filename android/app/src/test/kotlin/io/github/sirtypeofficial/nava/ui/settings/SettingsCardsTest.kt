// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import android.app.Application
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class SettingsCardsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun sectionCardIsAButtonWithItsTitle() {
        var clicks = 0
        compose.setContent {
            NavaTheme {
                SettingsSectionCard(
                    icon = Icons.Filled.PlayArrow,
                    title = "Playback",
                    summary = "Same list",
                    iconBackground = MaterialTheme.colorScheme.primary,
                    iconTint = MaterialTheme.colorScheme.onPrimary,
                    onClick = { clicks++ },
                    tag = "settings-card-playback",
                )
            }
        }
        compose.onNodeWithTag("settings-card-playback")
            .assertIsDisplayed()
            .assert(hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        compose.onNodeWithText("Playback").assertIsDisplayed()
        assertEquals(1, clicks)
    }

    @Test
    fun searchFieldIsShown() {
        compose.setContent {
            NavaTheme {
                SettingsSearchField(query = "", onQuery = {})
            }
        }
        compose.onNodeWithTag("settings-search").assertIsDisplayed().performTextInput("p")
        compose.onNodeWithText("Search settings").assertIsDisplayed()
    }
}
