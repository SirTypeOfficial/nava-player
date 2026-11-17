// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

enum class AuthErrorType {
    InvalidPhone,
    InvalidCode,
    InvalidPassword,
    InvalidCredentials,
    FloodWait,
    RegistrationNotSupported,
    QrExpired,
    Network,
    Unsupported,
    Unknown,
}

enum class CodeDelivery {
    TelegramMessage,
    Sms,
    SmsWord,
    SmsPhrase,
    Call,
    FlashCall,
    MissedCall,
    Fragment,
    Firebase,
    Other,
}

/** Login-code description. The phone number is never copied into this value. */
data class CodeInfo(
    val type: CodeDelivery,
    val length: Int,
    val nextType: CodeDelivery?,
    val timeoutSeconds: Int,
)

sealed interface AuthState {
    data object Unavailable : AuthState

    data object NeedsCredentials : AuthState

    data object WaitPhone : AuthState

    /** `tg://login?token=…` link from TDLib. The token is not logged. */
    data class WaitOtherDevice(val link: String) : AuthState

    data class WaitCode(val codeInfo: CodeInfo) : AuthState

    data class WaitPassword(val hint: String) : AuthState

    data object Ready : AuthState

    data object LoggingOut : AuthState

    data object Closed : AuthState

    data class Error(val type: AuthErrorType, val retryAfterSeconds: Int = 0) : AuthState
}
