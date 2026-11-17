// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.library.ClusterPlayStat
import io.github.sirtypeofficial.nava.model.ClusterId
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.settings.SongSortField
import io.github.sirtypeofficial.nava.ui.playback.sortedSongs
import io.github.sirtypeofficial.nava.ui.sampleRow
import org.junit.Assert.assertEquals
import org.junit.Test

class LibrarySongSortTest {
    @Test
    fun playCountAndLastPlayedKeepNullsLastAndBreakTiesByTitle() {
        val alpha = sampleRow("copy-a", "Alpha").let { row ->
            row.copy(copy = row.copy.copy(clusterId = ClusterId("cluster-a")))
        }
        val beta = sampleRow("copy-b", "Beta").let { row ->
            row.copy(copy = row.copy.copy(clusterId = ClusterId("cluster-b")))
        }
        val zebra = sampleRow("copy-z", "Zebra")
        val missing = sampleRow("copy-m", "Middle")
        val stats = mapOf(
            "cluster-a" to ClusterPlayStat(playCount = 2, lastPlayedAtMs = 100L),
            "cluster-b" to ClusterPlayStat(playCount = 2, lastPlayedAtMs = 50L),
            "copy-z" to ClusterPlayStat(playCount = 9, lastPlayedAtMs = 100L),
        )
        val rows = listOf(zebra, missing, beta, alpha)

        assertEquals(
            listOf("Alpha", "Beta", "Zebra", "Middle"),
            sortedSongs(rows, SongSort(SongSortField.PlayCount, descending = false), stats = stats).map { it.copy.title },
        )
        assertEquals(
            listOf("Zebra", "Alpha", "Beta", "Middle"),
            sortedSongs(rows, SongSort(SongSortField.PlayCount, descending = true), stats = stats).map { it.copy.title },
        )
        assertEquals(
            listOf("Beta", "Alpha", "Zebra", "Middle"),
            sortedSongs(rows, SongSort(SongSortField.LastPlayed, descending = false), stats = stats).map { it.copy.title },
        )
        assertEquals(
            listOf("Alpha", "Zebra", "Beta", "Middle"),
            sortedSongs(rows, SongSort(SongSortField.LastPlayed, descending = true), stats = stats).map { it.copy.title },
        )
    }
}
