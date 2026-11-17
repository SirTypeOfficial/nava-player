// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

data class AuthFailure(
    val type: AuthErrorType,
    val retryAfterSeconds: Int = 0,
)

sealed interface AuthSignal {
    data object Unavailable : AuthSignal

    data object ParametersNeeded : AuthSignal

    data object Phone : AuthSignal

    data class OtherDevice(val link: String) : AuthSignal

    data class Code(val info: CodeInfo) : AuthSignal

    data class Password(val hint: String) : AuthSignal

    data object Ready : AuthSignal

    data object LoggingOut : AuthSignal

    data object Closed : AuthSignal

    data object Registration : AuthSignal

    data class Failed(val failure: AuthFailure) : AuthSignal
}

fun reduceAuth(current: AuthState, signal: AuthSignal): AuthState {
    if (current is AuthState.Unavailable && signal !is AuthSignal.Unavailable) return current
    return when (signal) {
        AuthSignal.Unavailable -> AuthState.Unavailable
        AuthSignal.ParametersNeeded -> AuthState.NeedsCredentials
        AuthSignal.Phone -> AuthState.WaitPhone
        is AuthSignal.OtherDevice -> AuthState.WaitOtherDevice(signal.link)
        is AuthSignal.Code -> AuthState.WaitCode(signal.info)
        is AuthSignal.Password -> AuthState.WaitPassword(signal.hint)
        AuthSignal.Ready -> AuthState.Ready
        AuthSignal.LoggingOut -> AuthState.LoggingOut
        AuthSignal.Closed -> AuthState.Closed
        AuthSignal.Registration -> AuthState.Error(AuthErrorType.RegistrationNotSupported)
        is AuthSignal.Failed -> AuthState.Error(signal.failure.type, signal.failure.retryAfterSeconds)
    }
}

/**
 * One stable line for logcat. The QR link, phone, code, and password are never included.
 */
fun logAuth(logger: (String) -> Unit, signal: AuthSignal) {
    val line = when (signal) {
        AuthSignal.Unavailable -> "auth unavailable"
        AuthSignal.ParametersNeeded -> "auth parameters"
        AuthSignal.Phone -> "auth phone"
        is AuthSignal.OtherDevice -> "auth wait-other-device"
        is AuthSignal.Code -> "auth code"
        is AuthSignal.Password -> "auth password"
        AuthSignal.Ready -> "auth ready"
        AuthSignal.LoggingOut -> "auth logging-out"
        AuthSignal.Closed -> "auth closed"
        AuthSignal.Registration -> "auth registration"
        is AuthSignal.Failed -> "auth failed ${signal.failure.type.name}"
    }
    logger(line)
}

private val FLOOD_WAIT = Regex("""FLOOD_WAIT_(\d+)""")
private val RETRY_AFTER = Regex("""retry after (\d+)""", RegexOption.IGNORE_CASE)

/**
 * Maps a TDLib error code and message to a type. The message is not returned.
 * Code 406 is not inspected: TDLib forbids processing that message.
 */
fun classifyTdlibError(code: Int, message: String): AuthFailure {
    if (code == 406) return AuthFailure(AuthErrorType.Unknown)
    val flood = FLOOD_WAIT.find(message)?.groupValues?.getOrNull(1)?.toIntOrNull()
    if (flood != null) return AuthFailure(AuthErrorType.FloodWait, flood)
    if (code == 429) {
        val retry = RETRY_AFTER.find(message)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        return AuthFailure(AuthErrorType.FloodWait, retry)
    }
    val token = message.substringBefore(':').trim().substringBefore(' ')
    return when (token) {
        "PHONE_NUMBER_INVALID", "PHONE_NUMBER_BANNED" -> AuthFailure(AuthErrorType.InvalidPhone)
        "PHONE_CODE_INVALID", "PHONE_CODE_EXPIRED", "PHONE_CODE_EMPTY" -> AuthFailure(AuthErrorType.InvalidCode)
        "PASSWORD_HASH_INVALID" -> AuthFailure(AuthErrorType.InvalidPassword)
        "PHONE_NUMBER_UNOCCUPIED" -> AuthFailure(AuthErrorType.RegistrationNotSupported)
        "API_ID_INVALID" -> AuthFailure(AuthErrorType.InvalidCredentials)
        "AUTH_TOKEN_EXPIRED", "AUTH_TOKEN_INVALID", "QR_CODE_EXPIRED" -> AuthFailure(AuthErrorType.QrExpired)
        else -> when (code) {
            500, 502, 503 -> AuthFailure(AuthErrorType.Network)
            else -> AuthFailure(AuthErrorType.Unknown)
        }
    }
}
