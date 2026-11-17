// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.telegram

import io.github.sirtypeofficial.nava.telegram.AuthErrorType
import io.github.sirtypeofficial.nava.telegram.AuthState
import io.github.sirtypeofficial.nava.telegram.CodeDelivery
import io.github.sirtypeofficial.nava.telegram.CodeInfo
import io.github.sirtypeofficial.nava.telegram.DownloadProgress
import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import io.github.sirtypeofficial.nava.telegram.TelegramChat
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import io.github.sirtypeofficial.nava.ui.runVmTest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class TelegramLoginViewModelTest {
    @Test
    fun eachAuthStateIsShownAndAnErrorKeepsTheStep() = runVmTest {
        val fake = FakeTelegramClient()
        val viewModel = TelegramLoginViewModel(fake, ioDispatcher = StandardTestDispatcher(testScheduler))
        runCurrent()
        assertEquals(AuthState.NeedsCredentials, viewModel.state.value.step)

        fake.emit(AuthState.WaitPhone)
        runCurrent()
        assertEquals(AuthState.WaitPhone, viewModel.state.value.step)

        val code = AuthState.WaitCode(CodeInfo(CodeDelivery.Sms, 5, null, 0))
        fake.emit(code)
        runCurrent()
        assertEquals(code, viewModel.state.value.step)

        fake.emit(AuthState.Error(AuthErrorType.InvalidCode))
        runCurrent()
        assertEquals(code, viewModel.state.value.step)
        assertEquals(AuthErrorType.InvalidCode, viewModel.state.value.failure)

        fake.emit(AuthState.WaitPassword("hint"))
        runCurrent()
        assertEquals(AuthState.WaitPassword("hint"), viewModel.state.value.step)
        assertNull(viewModel.state.value.failure)

        fake.emit(AuthState.Ready)
        runCurrent()
        assertEquals(AuthState.Ready, viewModel.state.value.auth)

        fake.emit(AuthState.LoggingOut)
        runCurrent()
        assertEquals(AuthState.LoggingOut, viewModel.state.value.step)

        fake.emit(AuthState.Closed)
        runCurrent()
        assertEquals(AuthState.Closed, viewModel.state.value.step)

        fake.emit(AuthState.Error(AuthErrorType.RegistrationNotSupported))
        runCurrent()
        assertEquals(AuthState.Closed, viewModel.state.value.step)
        assertEquals(AuthErrorType.RegistrationNotSupported, viewModel.state.value.failure)

        val blocked = TelegramLoginViewModel(
            FakeTelegramClient(AuthState.Unavailable),
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        runCurrent()
        assertEquals(AuthState.Unavailable, blocked.state.value.auth)
    }

    @Test
    fun submitsWalkPhoneCodePasswordAndLogout() = runVmTest {
        val fake = FakeTelegramClient()
        val viewModel = TelegramLoginViewModel(
            fake,
            initialApiId = "4",
            initialApiHash = "hash",
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        runCurrent()
        assertEquals("4", viewModel.state.value.apiId)
        viewModel.submitCredentials()
        runCurrent()
        assertEquals(AuthState.WaitPhone, viewModel.state.value.step)

        viewModel.onPhone("+100")
        viewModel.submitPhone()
        runCurrent()
        assertEquals(CodeDelivery.Sms, (viewModel.state.value.step as AuthState.WaitCode).codeInfo.type)

        viewModel.onCode("12345")
        viewModel.submitCode()
        runCurrent()
        assertEquals(AuthState.WaitPassword("hint"), viewModel.state.value.step)

        viewModel.onPassword("secret")
        viewModel.submitPassword()
        runCurrent()
        assertEquals(AuthState.Ready, viewModel.state.value.auth)

        viewModel.logOut()
        runCurrent()
        assertEquals(AuthState.Closed, viewModel.state.value.auth)
        assertEquals(listOf("credentials", "phone", "code", "password", "logout"), fake.calls)
    }

    @Test
    fun builtInKeysSkipTheCredentialStep() = runVmTest {
        val fake = FakeTelegramClient()
        val viewModel = TelegramLoginViewModel(
            fake,
            initialApiId = "12345",
            initialApiHash = "build-hash",
            builtInCredentials = true,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        assertEquals(AuthState.WaitPhone, viewModel.state.value.step)
        assertEquals(true, viewModel.state.value.connecting)
        advanceUntilIdle()
        assertEquals(listOf("credentials"), fake.calls)
        assertEquals(AuthState.WaitPhone, viewModel.state.value.step)
        assertEquals(false, viewModel.state.value.connecting)
    }

    @Test
    fun overrideStillOpensTheCredentialStep() = runVmTest {
        val fake = FakeTelegramClient()
        val viewModel = TelegramLoginViewModel(
            fake,
            initialApiId = "12345",
            initialApiHash = "build-hash",
            builtInCredentials = true,
            credentialOverride = true,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        advanceUntilIdle()
        assertEquals(emptyList<String>(), fake.calls)
        assertEquals(AuthState.NeedsCredentials, viewModel.state.value.step)
        viewModel.submitCredentials()
        runCurrent()
        assertEquals(listOf("credentials"), fake.calls)
    }

    @Test
    fun storedCredentialsAreNotOverriddenByBuiltInKeys() = runVmTest {
        val fake = FakeTelegramClient()
        TelegramLoginViewModel(
            fake,
            initialApiId = "12345",
            initialApiHash = "build-hash",
            hasStoredCredentials = { true },
            builtInCredentials = true,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        advanceUntilIdle()
        assertEquals(emptyList<String>(), fake.calls)
    }

    @Test
    fun withoutBuiltInKeysNothingIsSubmitted() = runVmTest {
        val fake = FakeTelegramClient()
        val viewModel = TelegramLoginViewModel(fake, ioDispatcher = StandardTestDispatcher(testScheduler))
        advanceUntilIdle()
        assertEquals(emptyList<String>(), fake.calls)
        assertEquals(AuthState.NeedsCredentials, viewModel.state.value.step)
    }

    @Test
    fun floodWaitDisablesSubmit() = runVmTest {
        val fake = FakeTelegramClient(AuthState.WaitPhone)
        val viewModel = TelegramLoginViewModel(fake, ioDispatcher = StandardTestDispatcher(testScheduler))
        runCurrent()
        fake.emit(AuthState.Error(AuthErrorType.FloodWait, retryAfterSeconds = 30))
        runCurrent()
        assertEquals(30, viewModel.state.value.retryAfterSeconds)
        viewModel.onPhone("+100")
        viewModel.submitPhone()
        runCurrent()
        assertFalse(fake.calls.contains("phone"))

        // Let the countdown run out so no delayed work outlives the test's Main dispatcher.
        advanceUntilIdle()
        assertEquals(0, viewModel.state.value.retryAfterSeconds)
    }

    @Test
    fun qrLoginRefreshesThenConfirmsWithPasswordOrReady() = runVmTest {
        val fake = FakeTelegramClient(AuthState.WaitPhone)
        val viewModel = TelegramLoginViewModel(fake, ioDispatcher = StandardTestDispatcher(testScheduler))
        runCurrent()
        viewModel.requestQrCode()
        runCurrent()
        assertEquals(listOf("qr"), fake.calls)
        assertEquals(AuthState.WaitOtherDevice("tg://login?token=one"), viewModel.state.value.step)

        fake.emit(AuthState.WaitOtherDevice("tg://login?token=two"))
        runCurrent()
        assertEquals(AuthState.WaitOtherDevice("tg://login?token=two"), viewModel.state.value.step)

        fake.emit(AuthState.Error(AuthErrorType.QrExpired))
        runCurrent()
        assertEquals(AuthState.WaitOtherDevice("tg://login?token=two"), viewModel.state.value.step)
        assertEquals(AuthErrorType.QrExpired, viewModel.state.value.failure)

        fake.emit(AuthState.WaitPassword("hint"))
        runCurrent()
        assertEquals(AuthState.WaitPassword("hint"), viewModel.state.value.step)
        assertNull(viewModel.state.value.failure)

        fake.emit(AuthState.Ready)
        runCurrent()
        assertEquals(AuthState.Ready, viewModel.state.value.auth)
    }

    @Test
    fun qrConfirmationCanSkipThePassword() = runVmTest {
        val link = AuthState.WaitOtherDevice("tg://login?token=one")
        val fake = FakeTelegramClient(link)
        val viewModel = TelegramLoginViewModel(fake, ioDispatcher = StandardTestDispatcher(testScheduler))
        runCurrent()
        assertEquals(link, viewModel.state.value.step)
        fake.emit(AuthState.Ready)
        runCurrent()
        assertEquals(AuthState.Ready, viewModel.state.value.auth)
    }

    @Test
    fun usePhoneNumberReturnsToTheExistingPhoneFlow() = runVmTest {
        val fake = FakeTelegramClient(AuthState.WaitPhone)
        val viewModel = TelegramLoginViewModel(fake, ioDispatcher = StandardTestDispatcher(testScheduler))
        runCurrent()
        viewModel.requestQrCode()
        runCurrent()
        viewModel.usePhoneNumber()
        assertEquals(AuthState.WaitPhone, viewModel.state.value.step)

        fake.emit(AuthState.WaitOtherDevice("tg://login?token=two"))
        runCurrent()
        assertEquals(AuthState.WaitPhone, viewModel.state.value.step)

        viewModel.requestQrCode()
        assertEquals(AuthState.WaitOtherDevice("tg://login?token=two"), viewModel.state.value.step)
        assertEquals(listOf("qr"), fake.calls)

        viewModel.usePhoneNumber()
        viewModel.onPhone("+100")
        viewModel.submitPhone()
        runCurrent()
        assertEquals(listOf("qr", "phone"), fake.calls)
        assertEquals(CodeDelivery.Sms, (viewModel.state.value.step as AuthState.WaitCode).codeInfo.type)
    }
}

private class FakeTelegramClient(
    initial: AuthState = AuthState.NeedsCredentials,
) : TelegramClient {
    private val mutable = MutableStateFlow(initial)
    override val authState: StateFlow<AuthState> = mutable
    val calls = mutableListOf<String>()

    fun emit(state: AuthState) {
        mutable.value = state
    }

    override suspend fun setCredentials(apiId: Int, apiHash: String) {
        calls += "credentials"
        mutable.value = AuthState.WaitPhone
    }

    override suspend fun submitPhone(phone: String) {
        calls += "phone"
        mutable.value = AuthState.WaitCode(CodeInfo(CodeDelivery.Sms, 5, null, 0))
    }

    override suspend fun requestQrCodeAuthentication() {
        calls += "qr"
        mutable.value = AuthState.WaitOtherDevice("tg://login?token=one")
    }

    override suspend fun submitCode(code: String) {
        calls += "code"
        mutable.value = AuthState.WaitPassword("hint")
    }

    override suspend fun submitPassword(password: String) {
        calls += "password"
        mutable.value = AuthState.Ready
    }

    override suspend fun logOut() {
        calls += "logout"
        mutable.value = AuthState.LoggingOut
        mutable.value = AuthState.Closed
    }

    override suspend fun chats(): List<TelegramChat> = emptyList()

    override suspend fun audioMessages(chatId: Long, fromMessageId: Long, limit: Int): List<TelegramAudio> =
        emptyList()

    override suspend fun downloadedPrefixSize(fileId: Int, offset: Long): Long = 0L

    override fun downloadFile(fileId: Int, priority: Int, offset: Long, limit: Long): Flow<DownloadProgress> =
        emptyFlow()
}
