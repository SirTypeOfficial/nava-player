// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.content.Context
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.local.MusicSource
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.model.NoopCrashReporter
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

fun localModule(context: Context): Module = module {
    single<MusicSource> {
        val dispatchers = get<NavaDispatchers>()
        val settings = get<SettingsRepository>()
        MediaStoreMusicSource(
            context = context,
            repository = get<LibraryRepository>(),
            scope = CoroutineScope(SupervisorJob() + dispatchers.io),
            io = dispatchers.io,
            scanFilter = { settings.libraryScan.first() },
            crashReporter = getOrNull<CrashReporter>() ?: NoopCrashReporter,
        )
    }
}
