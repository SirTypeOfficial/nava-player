// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.diagnostics.DebugLog
import io.github.sirtypeofficial.nava.model.NavaDiagnostics
import java.nio.file.Files
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en-w480dp-h800dp", application = Application::class)
class DebugLogScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        NavaDiagnostics.sink = null
        runCatching { stopKoin() }
    }

    @After
    fun tearDown() {
        NavaDiagnostics.sink = null
        runCatching { stopKoin() }
    }

    @Test
    fun screenShowsTheSharedLogAndClearEmptiesIt() {
        val file = Files.createTempDirectory("navalog").toFile().resolve("debug.log")
        val utc = TimeZone.getTimeZone("UTC")
        val log = DebugLog(file, clock = { 66_840_000L }, zone = utc)
        log.error("PLR01", "queue empty")
        startKoin { modules(module { single { log } }) }
        compose.setContent {
            NavaTheme(settings = ThemeSettings(reduceMotion = true)) {
                DebugLogRoute(onBack = {})
            }
        }
        compose.onNodeWithTag("debug_log_line").assertIsDisplayed()
        compose.onNodeWithText("E 18:34 PLR01 queue empty", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Copy all").performClick()
        val clipboard = compose.activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("E 18:34 PLR01 queue empty", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        compose.onNodeWithText("Clear").performClick()
        compose.onNodeWithText("No errors logged.").assertIsDisplayed()
        compose.onNodeWithTag("debug_log_line").assertDoesNotExist()
        assertEquals("", file.readText())
        assertSame(log, GlobalContext.get().get<DebugLog>())
    }
}
