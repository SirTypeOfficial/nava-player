// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelStore
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.testing.TestNavHostController
import io.github.sirtypeofficial.nava.ui.shell.popRouteIfPresent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class SettingsBackStackTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var nav: NavHostController
    private var ownerRoute: String? = null

    @Test
    fun sourcesOpenedFromSettingsReturnsToSettings() {
        show()
        open(SETTINGS_ROUTE)
        open(SettingsDestination.Sources.route)
        assertEquals(SETTINGS_ROUTE, ownerRoute)
        back()
        assertEquals(SETTINGS_ROUTE, route())
    }

    @Test
    fun sourcesOpenedWithoutSettingsPopsTheCurrentScreen() {
        show()
        open(SettingsDestination.Sources.route)
        assertEquals(SettingsDestination.Sources.route, ownerRoute)
        back()
        assertEquals("home", route())
    }

    @Test
    fun playbackOpenedFromSettingsReturnsToSettings() {
        show()
        open(SETTINGS_ROUTE)
        open(SettingsDestination.Playback.route)
        assertEquals(SETTINGS_ROUTE, ownerRoute)
        back()
        assertEquals(SETTINGS_ROUTE, route())
    }

    @Test
    fun gearOnSourcesWithoutSettingsOpensSettings() {
        show()
        open(SettingsDestination.Sources.route)
        compose.runOnIdle { nav.openSettingsRoot() }
        compose.waitForIdle()
        assertEquals(SETTINGS_ROUTE, route())
    }

    @Test
    fun gearOnSourcesWithSettingsPopsToSettings() {
        show()
        open(SETTINGS_ROUTE)
        open(SettingsDestination.Sources.route)
        compose.runOnIdle { nav.openSettingsRoot() }
        compose.waitForIdle()
        assertEquals(SETTINGS_ROUTE, route())
    }

    @Test
    fun popOfAMissingRouteDoesNotThrow() {
        show()
        open("album/1")
        var popped = true
        compose.runOnIdle { popped = nav.popRouteIfPresent("library") }
        compose.waitForIdle()
        assertFalse(popped)
        assertEquals("album/{id}", route())
    }

    private fun show() {
        ownerRoute = null
        compose.setContent {
            val context = LocalContext.current
            val controller = remember {
                TestNavHostController(context).apply {
                    navigatorProvider.addNavigator(ComposeNavigator())
                    setViewModelStore(ViewModelStore())
                }
            }
            nav = controller
            NavHost(navController = controller, startDestination = "home") {
                composable("home") { Text("home") }
                composable(SETTINGS_ROUTE) { Text("settings") }
                composable(SettingsDestination.Sources.route) { entry ->
                    ownerRoute = controller.settingsStoreOwner(entry).destination.route
                    Text("sources")
                }
                composable(SettingsDestination.Playback.route) { entry ->
                    ownerRoute = controller.settingsStoreOwner(entry).destination.route
                    Text("playback")
                }
                composable(
                    route = "album/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { Text("album") }
            }
        }
        compose.waitForIdle()
    }

    private fun open(target: String) {
        compose.runOnIdle { nav.navigate(target) }
        compose.waitForIdle()
    }

    private fun back() {
        compose.runOnIdle { nav.leaveSettingsScreen() }
        compose.waitForIdle()
    }

    private fun route(): String? {
        var current: String? = null
        compose.runOnIdle { current = nav.currentDestination?.route }
        return current
    }
}
