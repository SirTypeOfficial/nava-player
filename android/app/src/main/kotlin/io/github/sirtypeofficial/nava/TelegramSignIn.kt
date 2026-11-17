// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava

import io.github.sirtypeofficial.nava.library.shouldStartTelegram

/**
 * TDLib sign-in is temporarily hidden for 0.8.1 and later.
 * Phone login, QR login, custom API keys, and chat or channel selection stay in the repo.
 * Do not delete that code. Set this to true to show the entry points and start TDLib again.
 * Music already saved by Telegram apps on the phone does not use this flag.
 */
const val ENABLE_TELEGRAM_SIGN_IN: Boolean = false

/** Settings route for the parked sign-in screen. Kept so a restored back stack can leave. */
const val TELEGRAM_SIGN_IN_ROUTE: String = "settings/telegram"

/** Library section of local files from Telegram app folders. No session. */
const val TELEGRAM_LIBRARY_ROUTE: String = "library/telegram"

/** Null while sign-in is parked, so navigation cannot open the login flow. */
fun telegramSignInRouteOrNull(): String? =
    if (ENABLE_TELEGRAM_SIGN_IN) TELEGRAM_SIGN_IN_ROUTE else null

/**
 * Search and other Telegram browse tiles open the local library while sign-in is parked.
 * They open the login route only when [ENABLE_TELEGRAM_SIGN_IN] is true.
 */
fun telegramBrowseRoute(): String = telegramSignInRouteOrNull() ?: TELEGRAM_LIBRARY_ROUTE

/** TDLib starts only when sign-in is enabled and a session or saved keys already exist. */
fun telegramClientMayStart(hasCredentials: Boolean, hadSession: Boolean): Boolean =
    ENABLE_TELEGRAM_SIGN_IN && shouldStartTelegram(hasCredentials, hadSession)
