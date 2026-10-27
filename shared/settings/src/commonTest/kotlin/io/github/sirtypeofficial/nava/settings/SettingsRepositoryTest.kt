// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem

class SettingsRepositoryTest {
    @Test
    fun hideDuplicatesDefaultsOffAndPersists() = runTest {
        val file = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("nava-settings-${Random.nextLong()}.preferences_pb")
        val store = PreferenceDataStoreFactory.createWithPath(
            produceFile = { file },
        )
        val repository = DataStoreSettingsRepository(store)
        assertEquals(false, repository.hideDuplicates.first())
        repository.setHideDuplicates(true)
        assertEquals(true, repository.hideDuplicates.first())
    }
}