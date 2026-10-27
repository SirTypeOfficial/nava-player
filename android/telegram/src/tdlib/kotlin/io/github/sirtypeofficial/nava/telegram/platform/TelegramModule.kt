// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram.platform

import android.content.Context
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import org.koin.core.module.Module
import org.koin.dsl.module

fun telegramModule(context: Context, applicationVersion: String): Module = module {
    single { TelegramCredentialStore(context.applicationContext) }
    single<TelegramClient> {
        TdlibTelegramClient(
            appContext = context.applicationContext,
            credentials = get(),
            applicationVersion = applicationVersion,
        )
    }
}
