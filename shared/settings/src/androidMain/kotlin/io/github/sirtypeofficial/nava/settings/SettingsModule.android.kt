// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module

fun settingsModule(context: Context): Module = module {
    single {
        val file = context.applicationContext.filesDir.resolve("nava.settings.preferences_pb")
        PreferenceDataStoreFactory.createWithPath(
            produceFile = { file.absolutePath.toPath() },
        )
    }
    single<SettingsRepository> { DataStoreSettingsRepository(get()) }
}
