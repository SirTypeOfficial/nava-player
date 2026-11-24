// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

data class QueueCandidate(
    val id: String,
    val albumKey: String?,
    val folderKey: String?,
    val fileName: String,
)

data class BuiltQueue(
    val ids: List<String>,
    val startIndex: Int,
)

object QueueBuilder {
    fun build(
        tapped: QueueCandidate,
        visible: List<QueueCandidate>,
        rule: NextUpRule,
        library: List<QueueCandidate> = emptyList(),
    ): BuiltQueue {
        val pool = library.ifEmpty { visible }
        val ordered = when (rule) {
            NextUpRule.SameContext -> visible.ifEmpty { listOf(tapped) }
            NextUpRule.SameFolder -> sameKey(pool, tapped) { it.folderKey }
            NextUpRule.SameAlbum -> sameKey(pool, tapped) { it.albumKey }
            NextUpRule.FileNameOrder -> fileNameOrder(pool, tapped)
            NextUpRule.WholeLibrary -> library.ifEmpty { visible }.ifEmpty { listOf(tapped) }
        }
        val withTapped = if (ordered.any { it.id == tapped.id }) ordered else ordered + tapped
        val index = withTapped.indexOfFirst { it.id == tapped.id }.coerceAtLeast(0)
        return BuiltQueue(withTapped.map { it.id }, index)
    }

    private fun sameKey(
        visible: List<QueueCandidate>,
        tapped: QueueCandidate,
        key: (QueueCandidate) -> String?,
    ): List<QueueCandidate> {
        val tappedKey = key(tapped) ?: return listOf(tapped)
        val matched = visible.filter { key(it) == tappedKey }
        return matched.ifEmpty { listOf(tapped) }
    }

    private fun fileNameOrder(visible: List<QueueCandidate>, tapped: QueueCandidate): List<QueueCandidate> {
        val folder = tapped.folderKey ?: return listOf(tapped)
        val matched = visible.filter { it.folderKey == folder }
        if (matched.isEmpty()) return listOf(tapped)
        return matched.sortedWith { left, right -> naturalCompare(left.fileName, right.fileName) }
    }
}

fun naturalCompare(left: String, right: String): Int {
    var i = 0
    var j = 0
    while (i < left.length && j < right.length) {
        val ca = left[i]
        val cb = right[j]
        if (ca.isDigit() && cb.isDigit()) {
            val aZero = i
            val bZero = j
            while (i < left.length && left[i] == '0') i++
            while (j < right.length && right[j] == '0') j++
            val aNum = i
            val bNum = j
            while (i < left.length && left[i].isDigit()) i++
            while (j < right.length && right[j].isDigit()) j++
            val aLen = i - aNum
            val bLen = j - bNum
            if (aLen != bLen) return aLen - bLen
            for (k in 0 until aLen) {
                val cmp = left[aNum + k].compareTo(right[bNum + k])
                if (cmp != 0) return cmp
            }
            val zeroCmp = (aNum - aZero) - (bNum - bZero)
            if (zeroCmp != 0) return zeroCmp
        } else {
            val cmp = ca.lowercaseChar().compareTo(cb.lowercaseChar())
            if (cmp != 0) return cmp
            i++
            j++
        }
    }
    return (left.length - i) - (right.length - j)
}
