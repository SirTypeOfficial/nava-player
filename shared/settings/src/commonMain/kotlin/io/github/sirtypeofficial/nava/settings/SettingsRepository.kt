// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SettingsRepository {
    val hideDuplicates: Flow<Boolean>
    suspend fun setHideDuplicates(enabled: Boolean)
}

class DataStoreSettingsRepository(
    private val store: DataStore<Preferences>,
) : SettingsRepository {
    override val hideDuplicates: Flow<Boolean> = store.data.map { prefs -> prefs[HIDE_DUPLICATES] ?: false }

    override suspend fun setHideDuplicates(enabled: Boolean) {
        store.edit { prefs -> prefs[HIDE_DUPLICATES] = enabled }
    }

    private companion object {
        val HIDE_DUPLICATES = booleanPreferencesKey("hide_duplicates")
    }
}
