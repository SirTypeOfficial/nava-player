// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import io.github.sirtypeofficial.nava.designsystem.NavaDesignStyle
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class ThemeSwatchTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun accentSwatchesAnnounceNameAndNumber() {
        compose.setContent {
            NavaTheme {
                ThemeAccentSwatchesRow(selected = null, onSelect = {})
            }
        }
        compose.onNodeWithText("Style color").assertIsDisplayed()
        compose.onNodeWithContentDescription("Accent 1, Ink").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Accent 10, Slate").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun styleChipsAnnounceNameAndNumber() {
        compose.setContent {
            NavaTheme {
                ThemeStyleRow(selected = NavaDesignStyle.ImmersiveAudio, onSelect = {})
            }
        }
        compose.onNodeWithContentDescription("Immersive Audio, 1", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Retro, 9", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun themeSectionShowsPreviewAndPersonalization() {
        compose.setContent {
            NavaTheme {
                ThemeSettingsBody(
                    state = SettingsUiState(),
                    onMode = {},
                    onStyle = {},
                    onAccent = {},
                    onArtwork = {},
                    onBlur = {},
                    onCorner = {},
                    onDensity = {},
                    onIntensity = {},
                    onGlass = {},
                    onMotion = {},
                )
            }
        }
        compose.onNodeWithTag("theme-preview").assertIsDisplayed()
        compose.onNodeWithText("Preview").assertIsDisplayed()
        compose.onAllNodesWithText("Compact")[0].assertIsDisplayed()
        compose.onNodeWithText("Glass intensity").assertIsDisplayed()
        compose.onNodeWithText("Black").assertIsDisplayed()
        compose.onNodeWithText("Immersive Audio").assertIsDisplayed()
        compose.onNodeWithText("Density").assertIsDisplayed()
        compose.onNodeWithText("Animation").assertIsDisplayed()
        compose.onNodeWithText("Device colors").assertDoesNotExist()
    }
}
