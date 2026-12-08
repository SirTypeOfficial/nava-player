// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.library.ClusterPlayStat
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakePermissions
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.FakeScanner
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.playlist.SmartList
import io.github.sirtypeofficial.nava.ui.playlist.smartPageCount
import io.github.sirtypeofficial.nava.ui.runVmTest
import io.github.sirtypeofficial.nava.ui.sampleRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryHubCountTest {
    @Test
    fun mostPlayedAndRecentlyPickedMatchTheListPage() = runVmTest {
        val songs = (1..20).map { index -> sampleRow("c$index", "Song $index") }
        val stats = songs.associate { row -> row.copy.id.value to ClusterPlayStat(1, 1L) }
        val page = CountingSmartLists(mostPlayed = 26, recentlyPicked = 5)
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(MutableStateFlow(songs)),
            FakePlayerController(),
            FakePermissions(true),
            FakeScanner(),
            FakeSettings(),
            clusterStats = MutableStateFlow(stats),
            smartLists = page,
        )
        advanceUntilIdle()
        val home = viewModel.state.value.home
        val mostOnPage = smartPageCount(page.rows(SmartList.MostPlayed))
        val pickedOnPage = smartPageCount(page.rows(SmartList.RecentlyPicked))
        assertEquals(26, mostOnPage)
        assertEquals(5, pickedOnPage)
        assertEquals(mostOnPage, home.mostPlayed)
        assertEquals(pickedOnPage, home.recentlyPicked)
        val pane = SmartList.entries.associateWith { list -> smartPageCount(page.rows(list)) }
        assertEquals(pane.getValue(SmartList.MostPlayed), home.mostPlayed)
        assertEquals(pane.getValue(SmartList.RecentlyPicked), home.recentlyPicked)
    }
}
