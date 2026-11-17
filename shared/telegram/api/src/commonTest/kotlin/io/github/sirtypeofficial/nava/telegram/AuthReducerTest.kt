// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthReducerTest {
    private val sms = CodeInfo(CodeDelivery.Sms, length = 5, nextType = null, timeoutSeconds = 30)

    @Test
    fun walksPhoneCodePasswordReadyAndLogout() {
        var state: AuthState = AuthState.NeedsCredentials
        state = reduceAuth(state, AuthSignal.Phone)
        assertEquals(AuthState.WaitPhone, state)
        state = reduceAuth(state, AuthSignal.Code(sms))
        assertEquals(AuthState.WaitCode(sms), state)
        state = reduceAuth(state, AuthSignal.Password("hint"))
        assertEquals(AuthState.WaitPassword("hint"), state)
        state = reduceAuth(state, AuthSignal.Ready)
        assertEquals(AuthState.Ready, state)
        state = reduceAuth(state, AuthSignal.LoggingOut)
        assertEquals(AuthState.LoggingOut, state)
        state = reduceAuth(state, AuthSignal.Closed)
        assertEquals(AuthState.Closed, state)
    }

    @Test
    fun registrationAndFloodStayOnTheLoginStep() {
        val registration = reduceAuth(AuthState.WaitPhone, AuthSignal.Registration)
        assertEquals(AuthState.Error(AuthErrorType.RegistrationNotSupported), registration)
        val flood = reduceAuth(
            AuthState.WaitCode(sms),
            AuthSignal.Failed(AuthFailure(AuthErrorType.FloodWait, retryAfterSeconds = 12)),
        )
        assertEquals(AuthState.Error(AuthErrorType.FloodWait, 12), flood)
    }

    @Test
    fun requestFailureBecomesAnErrorType() {
        val state = reduceAuth(
            AuthState.Ready,
            AuthSignal.Failed(AuthFailure(AuthErrorType.Network)),
        )
        assertEquals(AuthState.Error(AuthErrorType.Network), state)
        assertEquals(
            AuthState.Unavailable,
            reduceAuth(AuthState.Unavailable, AuthSignal.Phone),
        )
    }

    @Test
    fun qrLoginReachesPasswordOrReadyAndCanReturnToPhone() {
        val first = "tg://login?token=one"
        val second = "tg://login?token=two"
        var state = reduceAuth(AuthState.WaitPhone, AuthSignal.OtherDevice(first))
        assertEquals(AuthState.WaitOtherDevice(first), state)
        state = reduceAuth(state, AuthSignal.OtherDevice(second))
        assertEquals(AuthState.WaitOtherDevice(second), state)
        assertEquals(AuthState.WaitPassword("hint"), reduceAuth(state, AuthSignal.Password("hint")))
        assertEquals(AuthState.Ready, reduceAuth(state, AuthSignal.Ready))
        assertEquals(AuthState.WaitPhone, reduceAuth(state, AuthSignal.Phone))
    }

    @Test
    fun qrLinkIsNotLoggedAndExpiryDropsTheMessage() {
        val token = "secret-token-value"
        val expired = classifyTdlibError(400, "AUTH_TOKEN_EXPIRED: tg://login?token=$token")
        assertEquals(AuthErrorType.QrExpired, expired.type)
        assertEquals(0, expired.retryAfterSeconds)
        assertEquals(AuthErrorType.QrExpired, classifyTdlibError(400, "AUTH_TOKEN_INVALID").type)
        assertEquals(AuthErrorType.QrExpired, classifyTdlibError(400, "QR_CODE_EXPIRED").type)
        val lines = mutableListOf<String>()
        logAuth({ lines += it }, AuthSignal.OtherDevice("tg://login?token=$token"))
        logAuth({ lines += it }, AuthSignal.Failed(AuthFailure(AuthErrorType.QrExpired)))
        assertEquals(listOf("auth wait-other-device", "auth failed QrExpired"), lines)
        assertFalse(lines.any { token in it || "tg://" in it })
    }

    @Test
    fun classifierDropsMessageText() {
        val invalid = classifyTdlibError(400, "PHONE_NUMBER_INVALID: +10000000000")
        assertEquals(AuthErrorType.InvalidPhone, invalid.type)
        assertEquals(0, invalid.retryAfterSeconds)
        assertEquals(AuthErrorType.InvalidCode, classifyTdlibError(400, "PHONE_CODE_INVALID").type)
        assertEquals(AuthErrorType.InvalidPassword, classifyTdlibError(400, "PASSWORD_HASH_INVALID").type)
        assertEquals(
            AuthErrorType.RegistrationNotSupported,
            classifyTdlibError(400, "PHONE_NUMBER_UNOCCUPIED").type,
        )
        assertEquals(AuthErrorType.InvalidCredentials, classifyTdlibError(400, "API_ID_INVALID").type)
        val flood = classifyTdlibError(429, "FLOOD_WAIT_9")
        assertEquals(AuthErrorType.FloodWait, flood.type)
        assertEquals(9, flood.retryAfterSeconds)
        val retry = classifyTdlibError(429, "Too Many Requests: retry after 4")
        assertEquals(4, retry.retryAfterSeconds)
        assertEquals(AuthErrorType.Network, classifyTdlibError(503, "Timeout").type)
        val hidden = classifyTdlibError(406, "PHONE_CODE_INVALID +10000000000")
        assertEquals(AuthErrorType.Unknown, hidden.type)
        assertTrue(hidden.retryAfterSeconds == 0)
    }
}
