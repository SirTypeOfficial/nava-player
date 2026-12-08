// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import io.github.sirtypeofficial.nava.designsystem.NavaAnimationIntensity
import io.github.sirtypeofficial.nava.designsystem.NavaShell
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.navaMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        compose.onNodeWithTag("shell-nav-pill").assertHeightIsEqualTo(NavaShell.navBar)
        compose.onNodeWithTag("shell-search").assertHeightIsEqualTo(NavaSpacing.touch)
    }

    @Test
    fun largeFontHidesLabelsAndKeepsTheNames() {
        compose.setContent {
            NavaTheme {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale = NavaShell.LABEL_HIDE_FONT_SCALE),
                ) {
                    ShellChrome(
                        selected = ShellTab.Library,
                        searchSelected = false,
                        onSelect = {},
                        onSearch = {},
                    )
                }
            }
        }
        compose.onNodeWithText("Home").assertDoesNotExist()
        compose.onNodeWithText("Library").assertDoesNotExist()
        compose.onNodeWithContentDescription("Home").assertIsDisplayed()
        compose.onNodeWithContentDescription("Library").assertIsDisplayed()
        compose.onNodeWithContentDescription("Folders").assertIsDisplayed()
        compose.onNodeWithContentDescription("Search").assertIsDisplayed()
    }

    @Test
    fun navAndSearchSitAboveAGestureInset() {
        compose.setContent {
            NavaTheme {
                Box(
                    Modifier
                        .fillMaxSize()
                        .testTag("shell-screen"),
                ) {
                    ShellDock(
                        navigationBarInset = 48.dp,
                        selected = ShellTab.Home,
                        searchSelected = false,
                        onSelect = {},
                        onSearch = {},
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
        val screen = compose.onNodeWithTag("shell-screen").fetchSemanticsNode().boundsInRoot
        val limit = screen.bottom - with(compose.density) { 48.dp.toPx() } + 0.5f
        val nav = compose.onNodeWithTag("shell-nav-pill").fetchSemanticsNode().boundsInRoot
        val search = compose.onNodeWithTag("shell-search").fetchSemanticsNode().boundsInRoot
        val home = compose.onNodeWithText("Home").fetchSemanticsNode().boundsInRoot
        assertTrue(nav.bottom <= limit)
        assertTrue(search.bottom <= limit)
        assertTrue(home.bottom <= limit)
    }

    @Test
    fun navHeightTokenAndIndicatorMotionFollowIntensity() {
        assertEquals(56, NavaShell.navBar.value.toInt())
        assertEquals(64, NavaShell.miniPlayer.value.toInt())
        assertEquals(200, shellIndicatorDurationMs(navaMotion(intensity = NavaAnimationIntensity.DEFAULT)))
        assertEquals(120, shellIndicatorDurationMs(navaMotion(intensity = NavaAnimationIntensity.REDUCED)))
        assertEquals(0, shellIndicatorDurationMs(navaMotion(reduceMotion = true)))
        assertEquals(0, shellIndicatorDurationMs(navaMotion(intensity = NavaAnimationIntensity.OFF)))
    }
}