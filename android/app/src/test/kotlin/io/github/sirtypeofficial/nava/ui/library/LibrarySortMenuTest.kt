// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.ui.components.GlassSortChoice
import io.github.sirtypeofficial.nava.ui.components.GlassSortMenu
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class LibrarySortMenuTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun popoverOptionsAreSelectableWithStateDescription() {
        var selected = "Title"
        var descending = false
        compose.setContent {
            NavaTheme {
                GlassSortMenu(
                    options = listOf(
                        GlassSortChoice("Title", "Title"),
                        GlassSortChoice("Artist", "Artist"),
                    ),
                    selectedId = selected,
                    descending = descending,
                    onSelect = { selected = it },
                    onToggleDirection = { descending = !descending },
                )
            }
        }
        compose.onNodeWithContentDescription("Sort").performClick()
        compose.onNode(hasText("Title") and selectedState("Selected"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        compose.onNode(hasText("Artist") and selectedState("Not selected"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
        compose.onNodeWithText("Artist").performClick()
        assertEquals("Artist", selected)
        compose.onNodeWithContentDescription("Sort").performClick()
        compose.onNodeWithText("Ascending").performClick()
        assertEquals(true, descending)
    }

    private fun selectedState(value: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value)
}
