// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import android.app.Application
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.local.ShizukuAvailability
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class SourcesShizukuCardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun notInstalledOffersGetShizukuAndTheSteps() {
        var opened = 0
        show(ShizukuAvailability.NotInstalled, songs = 0, onGet = { opened++ })
        compose.onNodeWithText("Not installed").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Optional and read-only", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Wireless debugging", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("shizuku_get").performScrollTo().performClick()
        assertEquals(1, opened)
    }

    @Test
    fun permissionNeededOffersGrant() {
        var granted = 0
        show(ShizukuAvailability.PermissionNeeded, songs = 0, onGrant = { granted++ })
        compose.onNodeWithText("Permission needed").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("shizuku_grant").performScrollTo().performClick()
        assertEquals(1, granted)
    }

    @Test
    fun permissionNeededDoesNotClaimItIsConnected() {
        show(ShizukuAvailability.PermissionNeeded, songs = 12)
        compose.onNodeWithText("Permission needed").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Connected", substring = true).assertDoesNotExist()
        compose.onNodeWithText("cannot list those folders", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun connectedShowsTheSongCountAndRescan() {
        var rescans = 0
        show(ShizukuAvailability.Connected, songs = 4, onRescan = { rescans++ })
        compose.onNodeWithText("Connected \u2014 4 songs").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("shizuku_rescan").performScrollTo().performClick()
        assertEquals(1, rescans)
    }

    private fun show(
        state: ShizukuAvailability,
        songs: Int,
        onGet: () -> Unit = {},
        onGrant: () -> Unit = {},
        onRescan: () -> Unit = {},
    ) {
        compose.setContent {
            NavaTheme {
                SourcesSettingsScreen(
                    savedCount = 0,
                    scanning = false,
                    musicGranted = true,
                    downloadGranted = true,
                    mediaNeedsGrant = false,
                    onBack = {},
                    onRescan = onRescan,
                    onGrantSaved = {},
                    onGrantDownload = {},
                    onGrantMedia = {},
                    shizuku = state,
                    shizukuSongs = songs,
                    onGetShizuku = onGet,
                    onGrantShizuku = onGrant,
                )
            }
        }
    }
}
