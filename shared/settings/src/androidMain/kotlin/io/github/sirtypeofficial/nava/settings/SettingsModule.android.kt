// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module

internal const val SETTINGS_FILE_NAME = "nava.settings.preferences_pb"

fun settingsModule(context: Context): Module = module {
    single {
        val appContext = context.applicationContext
        PreferenceDataStoreFactory.createWithPath(
            produceFile = { appContext.filesDir.resolve(SETTINGS_FILE_NAME).absolutePath.toPath() },
        )
    }
    single<SettingsRepository> { DataStoreSettingsRepository(get()) }
}
