// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.library.ListSort
import io.github.sirtypeofficial.nava.library.ListSortField
import io.github.sirtypeofficial.nava.ui.components.SortSheetButton
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en-w480dp-h800dp", application = Application::class)
class LibrarySortMenuTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun sheetOptionsAreSelectableAndDirectionIsAWord() {
        val sort = mutableStateOf(ListSort())
        compose.setContent {
            NavaTheme {
                SortSheetButton(sort = sort.value, onSort = { sort.value = it })
            }
        }
        compose.onNodeWithContentDescription("Sort").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("sort_sheet").assertExists()
        listOf(
            "Title",
            "Artist",
            "Album",
            "Date added",
            "Play count",
            "Duration",
            "Last played",
            "File name",
            "Folder",
        ).forEach { label ->
            compose.onNodeWithText(label).assertExists()
        }
        compose.onNode(hasText("Title") and selectedState("Selected"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        compose.onNode(hasText("Artist") and selectedState("Not selected"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
        compose.onNodeWithText("Artist").performClick()
        assertEquals(ListSortField.Artist, sort.value.field)
        assertEquals(false, sort.value.descending)
        compose.onNodeWithContentDescription("Sort").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Descending").performClick()
        compose.waitForIdle()
        assertEquals(ListSortField.Artist, sort.value.field)
        assertEquals(true, sort.value.descending)
        compose.onNodeWithTag("sort_sheet").assertExists()
    }

    private fun selectedState(value: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value)
}
