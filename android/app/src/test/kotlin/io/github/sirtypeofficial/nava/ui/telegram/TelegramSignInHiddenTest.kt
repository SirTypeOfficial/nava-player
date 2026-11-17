// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.telegram

import android.app.Application
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import io.github.sirtypeofficial.nava.ENABLE_TELEGRAM_SIGN_IN
import io.github.sirtypeofficial.nava.TELEGRAM_SIGN_IN_ROUTE
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.telegramBrowseRoute
import io.github.sirtypeofficial.nava.telegramClientMayStart
import io.github.sirtypeofficial.nava.telegramSignInRouteOrNull
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.home.HomeScreen
import io.github.sirtypeofficial.nava.ui.home.HomeUiState
import io.github.sirtypeofficial.nava.ui.settings.SettingsCatalog
import io.github.sirtypeofficial.nava.ui.settings.SettingsRootRoute
import io.github.sirtypeofficial.nava.ui.settings.SettingsSearchTarget
import io.github.sirtypeofficial.nava.ui.settings.SettingsViewModel
import io.github.sirtypeofficial.nava.ui.settings.settingsSearchHits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class TelegramSignInGateTest {
    @Test
    fun signInIsOffAndCannotStartTdlib() {
        assertFalse(ENABLE_TELEGRAM_SIGN_IN)
        assertNull(telegramSignInRouteOrNull())
        assertEquals("settings/telegram", TELEGRAM_SIGN_IN_ROUTE)
        assertEquals("library/telegram", telegramBrowseRoute())
        assertFalse(telegramClientMayStart(hasCredentials = true, hadSession = true))
        assertFalse(telegramClientMayStart(hasCredentials = false, hadSession = true))
        assertFalse(telegramClientMayStart(hasCredentials = true, hadSession = false))
    }

    @Test
    fun settingsSearchKeepsTheAccountEntryButDoesNotOfferIt() {
        assertTrue(SettingsCatalog.any { it.id == "telegram" && it.target is SettingsSearchTarget.Telegram })
        listOf("sign in", "login", "telegram", "ورود", "حساب").forEach { query ->
            assertTrue(settingsSearchHits(query).none { it.target is SettingsSearchTarget.Telegram })
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class TelegramSignInHiddenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun settingsHasNoSignInCardOrSearchHit() {
        compose.setContent {
            val viewModel = remember { SettingsViewModel(FakeSettings(), FakeLibraryRepository()) }
            NavaTheme {
                SettingsRootRoute(viewModel = viewModel, onOpen = {}, onTelegram = {})
            }
        }
        compose.onNodeWithTag("settings-card-telegram").assertDoesNotExist()
        compose.onNodeWithText("Sign in").assertDoesNotExist()
        compose.onNodeWithText("Custom API keys").assertDoesNotExist()
        compose.onNodeWithTag("settings-search").performTextInput("sign in")
        compose.onNodeWithText("No settings match that search.").assertExists()
        compose.onNodeWithText("Telegram").assertDoesNotExist()
    }

    @Test
    fun emptyHomeHasNoOpenTelegramAction() {
        showEmptyHome()
        compose.onNodeWithText("Scan this phone. Music Telegram already saved on it stays in your library.").assertExists()
        compose.onNodeWithText("Scan music").assertExists()
        compose.onNodeWithText("Open Telegram").assertDoesNotExist()
        compose.onNodeWithText("Sign in").assertDoesNotExist()
        compose.onNodeWithText("Log in with QR code").assertDoesNotExist()
    }

    @Test
    fun signInRouteDoesNotShowLogin() {
        compose.setContent {
            NavaTheme {
                TelegramRoute(onBack = {})
            }
        }
        compose.onNodeWithText(
            "Signing in to Telegram is turned off in this version. Music already saved by Telegram on this phone stays in your library.",
        ).assertExists()
        compose.onNodeWithContentDescription("Back").assertExists()
        compose.onNodeWithText("Log in with QR code").assertDoesNotExist()
        compose.onNodeWithText("api_id").assertDoesNotExist()
        compose.onNodeWithText("Phone number").assertDoesNotExist()
        compose.onNodeWithText("Custom API keys").assertDoesNotExist()
        compose.onNodeWithText("Sign in").assertDoesNotExist()
    }

    private fun showEmptyHome() {
        compose.setContent {
            NavaTheme {
                HomeScreen(
                    state = HomeUiState(loading = false),
                    onAlbum = {},
                    onPlaylist = {},
                    onSmartPlaylist = {},
                    onTelegram = {},
                    onSettings = {},
                    onScan = {},
                    onRetry = {},
                    onPlayTrack = { _, _ -> },
                    onPlayMix = {},
                    onPlayNext = {},
                    onAddToQueue = {},
                    onGrant = {},
                )
            }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "fa", application = Application::class)
class TelegramSignInHiddenFaTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun settingsHasNoSignIn() {
        compose.setContent {
            val viewModel = remember { SettingsViewModel(FakeSettings(), FakeLibraryRepository()) }
            NavaTheme {
                SettingsRootRoute(viewModel = viewModel, onOpen = {}, onTelegram = {})
            }
        }
        compose.onNodeWithTag("settings-card-telegram").assertDoesNotExist()
        compose.onNodeWithText("ورود").assertDoesNotExist()
        compose.onNodeWithTag("settings-search").performTextInput("ورود")
        compose.onNodeWithText("تنظیمی با این جستجو پیدا نشد.").assertExists()
        compose.onNodeWithText("تلگرام").assertDoesNotExist()
    }

    @Test
    fun emptyHomeHasNoOpenTelegramAction() {
        compose.setContent {
            NavaTheme {
                HomeScreen(
                    state = HomeUiState(loading = false),
                    onAlbum = {},
                    onPlaylist = {},
                    onSmartPlaylist = {},
                    onTelegram = {},
                    onSettings = {},
                    onScan = {},
                    onRetry = {},
                    onPlayTrack = { _, _ -> },
                    onPlayMix = {},
                    onPlayNext = {},
                    onAddToQueue = {},
                    onGrant = {},
                )
            }
        }
        compose.onNodeWithText(
            "موسیقی این گوشی را بررسی کن. آنچه تلگرام روی همین گوشی ذخیره کرده در کتابخانه می\u200cماند.",
        ).assertExists()
        compose.onNodeWithText("باز کردن تلگرام").assertDoesNotExist()
        compose.onNodeWithText("ورود").assertDoesNotExist()
    }

    @Test
    fun signInRouteDoesNotShowLogin() {
        compose.setContent {
            NavaTheme {
                TelegramRoute(onBack = {})
            }
        }
        compose.onNodeWithText(
            "ورود به تلگرام در این نسخه خاموش است. موسیقی\u200cای که تلگرام روی این گوشی ذخیره کرده در کتابخانه می\u200cماند.",
        ).assertExists()
        compose.onNodeWithContentDescription("بازگشت").assertExists()
        compose.onNodeWithText("ورود با کد QR").assertDoesNotExist()
    }
}
