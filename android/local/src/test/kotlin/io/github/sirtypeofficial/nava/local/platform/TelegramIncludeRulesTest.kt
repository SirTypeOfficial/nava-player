// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import io.github.sirtypeofficial.nava.local.TelegramDownloadLocations
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import org.junit.Assert.assertEquals
import org.junit.Test

class TelegramIncludeRulesTest {

    @Test
    fun telegramIncludeRulesAreFilteredOut() {
        val filter = LibraryScanFilter(
            includeFolders = setOf(
                "Android/media/org.telegram.messenger/Telegram",
                "Music"
            ),
            excludeFolders = setOf("Excluded")
        )
        val result = filter.withoutTelegramIncludeRules()
        assertEquals(setOf("Music"), result.includeFolders)
        assertEquals(setOf("Excluded"), result.excludeFolders)
    }

    @Test
    fun onlyTelegramIncludeResultsInEmptyInclude() {
        val filter = LibraryScanFilter(
            includeFolders = setOf("Music/Telegram"),
            excludeFolders = setOf("Excluded")
        )
        val result = filter.withoutTelegramIncludeRules()
        assertEquals(emptySet<String>(), result.includeFolders)
        assertEquals(setOf("Excluded"), result.excludeFolders)
    }

    @Test
    fun excludeRulesAreUnchanged() {
        val filter = LibraryScanFilter(
            includeFolders = setOf("Music", "Android/media/org.telegram.messenger/Telegram"),
            excludeFolders = setOf("Excluded", "Music/Telegram")
        )
        val result = filter.withoutTelegramIncludeRules()
        assertEquals(setOf("Music"), result.includeFolders)
        assertEquals(setOf("Excluded", "Music/Telegram"), result.excludeFolders)
    }
}