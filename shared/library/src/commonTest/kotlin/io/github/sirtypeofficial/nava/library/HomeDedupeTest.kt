// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import kotlin.test.Test
import kotlin.test.assertEquals

class HomeDedupeTest {
    @Test
    fun repeatedIdKeepsTheMostRecentRow() {
        val rows = listOf(
            entry("a", at = 1, count = 1),
            entry("b", at = 2, count = 1),
            entry("a", at = 5, count = 4),
        )
        val kept = dedupe(rows, limit = 10, sum = false)
        assertEquals(listOf("a", "b"), kept.map { it.id })
        assertEquals(5, kept.first().at)
        assertEquals(4, kept.first().count)
    }

    @Test
    fun twoClusterCopiesKeepThePreferredCopy() {
        val rows = listOf(
            entry("old", cluster = "c", preferred = false, at = 9),
            entry("other", cluster = "d", at = 3),
            entry("best", cluster = "c", preferred = true, at = 4),
        )
        val kept = dedupe(rows, limit = 10, sum = false)
        assertEquals(listOf("best", "other"), kept.map { it.id })
    }

    @Test
    fun playCountsOfMergedEntriesAreSummed() {
        val rows = listOf(
            entry("a", cluster = "c", preferred = true, at = 1, count = 2),
            entry("a", cluster = "c", preferred = true, at = 2, count = 3),
            entry("b", cluster = "c", preferred = false, at = 8, count = 4),
        )
        val kept = dedupe(rows, limit = 10, sum = true)
        assertEquals(listOf("a"), kept.map { it.id })
        assertEquals(9, kept.single().count)
        assertEquals(2, kept.single().at)
    }

    @Test
    fun limitIsFilledAfterDuplicatesAreRemoved() {
        val rows = listOf(
            entry("a", at = 5),
            entry("a", at = 1),
            entry("b", at = 4),
            entry("c", at = 3),
        )
        assertEquals(listOf("a", "b"), dedupe(rows, limit = 2, sum = false).map { it.id })
    }

    @Test
    fun orderOfFirstOccurrencesIsPreserved() {
        val rows = listOf(
            entry("c", at = 1),
            entry("a", at = 2),
            entry("b", at = 3),
            entry("a", at = 9),
        )
        assertEquals(listOf("c", "a", "b"), dedupe(rows, limit = 10, sum = false).map { it.id })
        assertEquals(9, dedupe(rows, limit = 10, sum = false)[1].at)
    }
}

private data class Entry(
    val id: String,
    val cluster: String,
    val preferred: Boolean,
    val at: Long,
    val count: Int,
)

private fun entry(
    id: String,
    cluster: String = id,
    preferred: Boolean = true,
    at: Long,
    count: Int = 1,
) = Entry(id, cluster, preferred, at, count)

private fun dedupe(rows: List<Entry>, limit: Int, sum: Boolean): List<Entry> = dedupeHomeShelf(
    rows = rows,
    limit = limit,
    sumPlayCounts = sum,
    id = { it.id },
    clusterKey = { it.cluster },
    preferred = { it.preferred },
    atMs = { it.at },
    playCount = { it.count },
    withPlayCount = { row, count -> row.copy(count = count) },
)
