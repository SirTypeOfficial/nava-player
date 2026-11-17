// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.telegram

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.telegram.AuthErrorType
import io.github.sirtypeofficial.nava.telegram.AuthState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class TelegramLoginScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun phoneStepOffersQrLoginAndHidesBuiltInCredentials() {
        var requested = false
        show(
            TelegramLoginUiState(
                auth = AuthState.WaitPhone,
                step = AuthState.WaitPhone,
                builtInCredentials = true,
            ),
            onRequestQr = { requested = true },
        )
        compose.onNodeWithText("Log in with QR code").assertIsDisplayed().performClick()
        compose.onNodeWithText("api_id").assertDoesNotExist()
        assertTrue(requested)
    }

    @Test
    fun connectingFrameDoesNotShowTheCredentialForm() {
        show(
            TelegramLoginUiState(
                auth = AuthState.NeedsCredentials,
                step = AuthState.WaitPhone,
                connecting = true,
                builtInCredentials = true,
            ),
        )
        compose.onNodeWithText("Connecting").assertIsDisplayed()
        compose.onNodeWithText("api_id").assertDoesNotExist()
    }

    @Test
    fun customKeysStillShowTheCredentialForm() {
        show(TelegramLoginUiState())
        compose.onNodeWithText("api_id").assertIsDisplayed()
        compose.onNodeWithText("Log in with QR code").assertDoesNotExist()
    }

    @Test
    fun qrStepShowsTheCodeAndRefreshes() {
        var link by mutableStateOf("tg://login?token=one")
        var usedPhone = false
        compose.setContent {
            val step = AuthState.WaitOtherDevice(link)
            NavaTheme {
                loginScreen(
                    TelegramLoginUiState(auth = step, step = step),
                    onUsePhone = { usedPhone = true },
                )
            }
        }
        compose.onNodeWithText("Link Desktop Device", substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("QR code for Telegram login").assertIsDisplayed()
        compose.onNodeWithText("QR code refreshed").assertDoesNotExist()

        link = "tg://login?token=two"
        compose.waitForIdle()
        compose.onNodeWithText("QR code refreshed").assertIsDisplayed()
        compose.onNodeWithContentDescription("QR code for Telegram login").assertIsDisplayed()
        compose.onNodeWithText("Use phone number instead").performScrollTo().performClick()
        assertTrue(usedPhone)
    }

    @Test
    fun qrAndNetworkErrorsUseTheExistingErrorLine() {
        val step = AuthState.WaitOtherDevice("tg://login?token=one")
        var failure by mutableStateOf(AuthErrorType.QrExpired)
        compose.setContent {
            NavaTheme {
                loginScreen(
                    TelegramLoginUiState(
                        auth = AuthState.Error(failure),
                        step = step,
                        failure = failure,
                    ),
                )
            }
        }
        compose.onNodeWithText("This QR code expired. Wait for a new one, or try again.")
            .performScrollTo()
            .assertIsDisplayed()

        failure = AuthErrorType.Network
        compose.waitForIdle()
        compose.onNodeWithText("No network connection.").performScrollTo().assertIsDisplayed()
    }

    private fun show(
        state: TelegramLoginUiState,
        onRequestQr: () -> Unit = {},
        onUsePhone: () -> Unit = {},
    ) {
        compose.setContent {
            NavaTheme {
                loginScreen(state, onRequestQr, onUsePhone)
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun loginScreen(
    state: TelegramLoginUiState,
    onRequestQr: () -> Unit = {},
    onUsePhone: () -> Unit = {},
) {
    TelegramLoginScreen(
        state = state,
        onBack = {},
        onApiId = {},
        onApiHash = {},
        onPhone = {},
        onCode = {},
        onPassword = {},
        onSubmitCredentials = {},
        onSubmitPhone = {},
        onSubmitCode = {},
        onSubmitPassword = {},
        onLogOut = {},
        onRequestQr = onRequestQr,
        onUsePhone = onUsePhone,
    )
}
