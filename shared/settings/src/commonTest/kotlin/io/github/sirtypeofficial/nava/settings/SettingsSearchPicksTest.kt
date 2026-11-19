// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/** Pre-written acceptance test for item s2. Agents must not edit this file. */
class SettingsSearchPicksTest {
    @Test
    fun picksPersistNewestFirstAndAreSeparateFromQueryHistory() = runTest {
        val store = PicksPreferencesStore()
        val settings = DataStoreSettingsRepository(store)
        assertTrue(settings.searchPicks.first().isEmpty())
        settings.rememberSearchPick("ms:external:1")
        settings.rememberSearchPick("saf:abc")
        settings.rememberSearchPick("ms:external:1")
        assertEquals(listOf("ms:external:1", "saf:abc"), settings.searchPicks.first())
        assertTrue(settings.searchHistory.first().isEmpty())

        val reopened = DataStoreSettingsRepository(store)
        assertEquals(listOf("ms:external:1", "saf:abc"), reopened.searchPicks.first())

        reopened.removeSearchPick("saf:abc")
        assertEquals(listOf("ms:external:1"), reopened.searchPicks.first())
        reopened.clearSearchPicks()
        assertTrue(reopened.searchPicks.first().isEmpty())
    }

}

private class PicksPreferencesStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val next = transform(state.value)
        state.value = next
        return next
    }
}
