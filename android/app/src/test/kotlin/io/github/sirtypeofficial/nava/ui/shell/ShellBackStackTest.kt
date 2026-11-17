// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.ViewModelStore
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.testing.TestNavHostController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class ShellBackStackTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var nav: NavHostController
    private var scrolls = 0

    @Test
    fun homeContentReturnsAfterLibraryAndFolders() {
        showShell()
        compose.onNodeWithText("home").assertIsDisplayed()
        tap(ShellTab.Library.route)
        compose.onNodeWithText("library").assertIsDisplayed()
        tap(ShellTab.Home.route)
        compose.onNodeWithText("home").assertIsDisplayed()
        tap(ShellTab.Folders.route)
        compose.onNodeWithText("folders").assertIsDisplayed()
        tap(ShellTab.Home.route)
        compose.onNodeWithText("home").assertIsDisplayed()
    }

    @Test
    fun reselectPopsToRootAndRootRequestsScroll() {
        showShell()
        open("album/1")
        assertEquals("album/{id}", route())
        tap(ShellTab.Home.route)
        assertEquals("home", route())
        assertEquals(0, scrolls)
        tap(ShellTab.Home.route)
        assertEquals("home", route())
        assertEquals(1, scrolls)
    }

    @Test
    fun switchingTabsRestoresEachStack() {
        showShell()
        open("album/1")
        tap(ShellTab.Library.route)
        assertEquals("library", route())
        open("artist/2")
        tap(ShellTab.Folders.route)
        open("folder/Music")
        tap(ShellTab.Home.route)
        assertEquals("album/{id}", route())
        tap(ShellTab.Library.route)
        assertEquals("artist/{id}", route())
        tap(ShellTab.Folders.route)
        assertEquals("folder/{path}", route())
        tap(ShellTab.Library.route)
        assertEquals("artist/{id}", route())
        assertEquals(0, scrolls)
        tap(ShellTab.Library.route)
        assertEquals("library", route())
        assertEquals(0, scrolls)
        tap(ShellTab.Library.route)
        assertEquals("library", route())
        assertEquals(1, scrolls)
    }

    @Test
    fun backPopsInsideTheTabThenHomeThenStops() {
        showShell()
        tap(ShellTab.Library.route)
        open("artist/2")
        assertTrue(pop())
        assertEquals("library", route())
        assertTrue(pop())
        assertEquals("home", route())
        assertFalse(pop())
        assertEquals("home", route())
    }

    @Test
    fun searchAndLibrarySectionKeepTheOtherTab() {
        showShell()
        open("album/1")
        tap(SHELL_SEARCH_ROUTE)
        assertEquals("search", route())
        compose.runOnIdle {
            nav.selectShellDestination(ShellTab.Library.route)
            nav.navigate("library/tab/Artists") { launchSingleTop = true }
        }
        compose.waitForIdle()
        assertEquals("library/tab/{tab}", route())
        tap(ShellTab.Home.route)
        assertEquals("album/{id}", route())
        tap(SHELL_SEARCH_ROUTE)
        assertEquals("search", route())
    }

    private fun showShell() {
        scrolls = 0
        compose.setContent {
            val context = LocalContext.current
            val controller = remember {
                TestNavHostController(context).apply {
                    navigatorProvider.addNavigator(ComposeNavigator())
                    setViewModelStore(ViewModelStore())
                }
            }
            nav = controller
            NavHost(navController = controller, startDestination = ShellTab.Home.route) {
                composable(ShellTab.Home.route) { Text("home") }
                composable(
                    route = "album/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { Text("album") }
                composable(ShellTab.Library.route) { Text("library") }
                composable(
                    route = "artist/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { Text("artist") }
                composable(ShellTab.Folders.route) { Text("folders") }
                composable(
                    route = "folder/{path}",
                    arguments = listOf(navArgument("path") { type = NavType.StringType }),
                ) { Text("folder") }
                composable(SHELL_SEARCH_ROUTE) { Text("search") }
                composable(
                    route = "library/tab/{tab}",
                    arguments = listOf(navArgument("tab") { type = NavType.StringType }),
                ) { Text("section") }
            }
        }
        compose.waitForIdle()
    }

    private fun open(route: String) {
        compose.runOnIdle { nav.navigate(route) }
        compose.waitForIdle()
    }

    private fun tap(route: String) {
        compose.runOnIdle {
            if (nav.selectShellDestination(route) == ShellSelect.AtRoot) scrolls++
        }
        compose.waitForIdle()
    }

    private fun pop(): Boolean {
        var popped = false
        // Models system back: NavHost disables its back handler when nothing sits under the
        // current entry, so the Activity finishes instead of popping the start destination.
        compose.runOnIdle { popped = nav.previousBackStackEntry != null && nav.popBackStack() }
        compose.waitForIdle()
        return popped
    }

    private fun route(): String? {
        var current: String? = null
        compose.runOnIdle { current = nav.currentDestination?.route }
        return current
    }
}
