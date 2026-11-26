// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import android.app.Application
import android.os.Looper
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.sirtypeofficial.nava.designsystem.NavaDesignStyle
import io.github.sirtypeofficial.nava.designsystem.NavaMotion
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.designsystem.contrastRatio
import io.github.sirtypeofficial.nava.designsystem.resolveNavaTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class HiddenSnackbarTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun snackbarColorsFollowEveryStyleAndClearContrast() {
        NavaDesignStyle.entries.forEach { style ->
            listOf(ThemeMode.Dark, ThemeMode.Light, ThemeMode.Amoled).forEach { mode ->
                val colors = resolveNavaTokens(
                    ThemeSettings(mode = mode, style = style),
                    dark = mode != ThemeMode.Light,
                ).colors
                val painted = navaSnackbarColors(colors)
                assertEquals(colors.elevated, painted.container)
                assertEquals(colors.textPrimary, painted.content)
                assertTrue(contrastRatio(painted.content, painted.container) + 0.001 >= 4.5)
                assertTrue(contrastRatio(painted.action, painted.container) + 0.001 >= 4.5)
            }
        }
    }

    @Test
    fun sharedHostPaintsTheTokenSnackbar() {
        val host = SnackbarHostState()
        lateinit var scope: CoroutineScope
        compose.setContent {
            NavaTheme {
                scope = rememberCoroutineScope()
                CompositionLocalProvider(LocalAccessibilityManager provides null) {
                    NavaSnackbarHost(host)
                }
            }
        }
        compose.runOnIdle {
            scope.launch {
                host.showSnackbar(
                    message = "Hidden from the library",
                    actionLabel = "Undo",
                    duration = navaSnackbarDuration(),
                )
            }
        }
        compose.onNodeWithTag("nava-snackbar").assertIsDisplayed()
        compose.onNodeWithText("Hidden from the library").assertIsDisplayed()
        compose.onNodeWithText("Undo").assertIsDisplayed()
    }

    @Test
    fun undoSnackbarUsesTheFourSecondToken() {
        assertEquals(4000, NavaMotion().snackbarMs)
        assertEquals(SnackbarDuration.Short, navaSnackbarDuration())
        assertEquals(4_000L, navaSnackbarTimeoutMs())
        assertTrue(navaSnackbarTimeoutMs(SnackbarDuration.Indefinite) > navaSnackbarTimeoutMs())
        assertFalse(snackbarDismissedByNavigation(null, "library"))
        assertFalse(snackbarDismissedByNavigation("library", "library"))
        assertTrue(snackbarDismissedByNavigation("library", "library/songs"))
    }

    @Test
    fun actionSnackbarDismissesWhenTheRouteChanges() {
        val host = SnackbarHostState()
        lateinit var scope: CoroutineScope
        compose.mainClock.autoAdvance = false
        compose.setContent {
            var route by remember { mutableStateOf("library") }
            scope = rememberCoroutineScope()
            LaunchedEffect(Unit) {
                delay(2_500)
                route = "library/songs"
            }
            Text("route:$route")
            val message = host.currentSnackbarData?.visuals?.message
            if (message != null) Text(message)
            DismissSnackbarOnNavigation(host, route)
            CompositionLocalProvider(LocalAccessibilityManager provides null) {
                SnackbarHost(hostState = host) {}
            }
        }
        showHidden(scope, host, navaSnackbarDuration())
        compose.onNodeWithText("route:library").assertIsDisplayed()
        compose.onNodeWithText("Hidden from the library").assertIsDisplayed()
        pump(2_500)
        compose.onNodeWithText("route:library/songs").assertIsDisplayed()
        assertNull(host.currentSnackbarData)
        compose.onNodeWithText("Hidden from the library").assertDoesNotExist()
    }

    @Test
    fun actionSnackbarDismissesAfterFourSeconds() {
        val host = SnackbarHostState()
        val scope = showHost(host, mutableStateOf("library"))
        showHidden(scope, host, navaSnackbarDuration())
        compose.onNodeWithText("Hidden from the library").assertIsDisplayed()
        pump(3_500)
        compose.onNodeWithText("Hidden from the library").assertIsDisplayed()
        pump(700)
        assertNull(host.currentSnackbarData)
        compose.onNodeWithText("Hidden from the library").assertDoesNotExist()
    }

    private fun showHost(host: SnackbarHostState, route: MutableState<String>): CoroutineScope {
        lateinit var scope: CoroutineScope
        compose.mainClock.autoAdvance = false
        compose.setContent {
            scope = rememberCoroutineScope()
            Text("route:${route.value}")
            val message = host.currentSnackbarData?.visuals?.message
            if (message != null) Text(message)
            DismissSnackbarOnNavigation(host, route.value)
            CompositionLocalProvider(LocalAccessibilityManager provides null) {
                SnackbarHost(hostState = host) {}
            }
        }
        return scope
    }

    private fun showHidden(scope: CoroutineScope, host: SnackbarHostState, duration: SnackbarDuration) {
        compose.runOnIdle {
            scope.launch {
                host.showSnackbar(
                    message = "Hidden from the library",
                    actionLabel = "Undo",
                    duration = duration,
                )
            }
        }
        var frames = 0
        while (host.currentSnackbarData == null && frames < 40) {
            pump(16)
            frames++
        }
        assertNotNull(host.currentSnackbarData)
        pump(200)
    }

    private fun pump(ms: Long) {
        compose.mainClock.advanceTimeBy(ms)
        shadowOf(Looper.getMainLooper()).idle()
    }
}
