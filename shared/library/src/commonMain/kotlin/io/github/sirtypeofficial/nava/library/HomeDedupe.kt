// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

/**
 * Collapses one home shelf.
 *
 * The same id is kept once, as its most recent row. The same cluster is kept once,
 * as a preferred copy when one exists. [sumPlayCounts] adds the play counts of every
 * merged row onto the survivor. Survivors stay in the order of their first row.
 * [limit] is applied after that collapse, so a duplicate near the front does not
 * leave the shelf short.
 */
fun <T> dedupeHomeShelf(
    rows: List<T>,
    limit: Int,
    sumPlayCounts: Boolean,
    id: (T) -> String,
    clusterKey: (T) -> String,
    preferred: (T) -> Boolean,
    atMs: (T) -> Long,
    playCount: (T) -> Int,
    withPlayCount: (T, Int) -> T,
): List<T> {
    if (limit <= 0 || rows.isEmpty()) return emptyList()
    val byId = LinkedHashMap<String, MutableList<Int>>()
    rows.forEachIndexed { index, row -> byId.getOrPut(id(row)) { mutableListOf() }.add(index) }
    val afterId = ArrayList<Collapsed<T>>(byId.size)
    for (indices in byId.values) {
        val winner = indices.maxWith(compareBy<Int> { atMs(rows[it]) }.thenBy { it })
        val count = if (sumPlayCounts) indices.sumOf { playCount(rows[it]) } else playCount(rows[winner])
        afterId += Collapsed(indices.min(), rows[winner], count)
    }
    val byCluster = LinkedHashMap<String, MutableList<Collapsed<T>>>()
    for (row in afterId) byCluster.getOrPut(clusterKey(row.value)) { mutableListOf() }.add(row)
    val merged = ArrayList<Collapsed<T>>(byCluster.size)
    for (group in byCluster.values) {
        val pool = group.filter { preferred(it.value) }.ifEmpty { group }
        val winner = pool.maxWith(compareBy<Collapsed<T>> { atMs(it.value) }.thenBy { it.index })
        val count = if (sumPlayCounts) group.sumOf { it.count } else winner.count
        merged += Collapsed(group.minOf { it.index }, winner.value, count)
    }
    return merged
        .sortedBy { it.index }
        .take(limit)
        .map { withPlayCount(it.value, it.count) }
}

private data class Collapsed<T>(val index: Int, val value: T, val count: Int)
