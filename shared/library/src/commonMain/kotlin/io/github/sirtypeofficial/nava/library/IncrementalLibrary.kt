// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.HiddenItemEntity
import io.github.sirtypeofficial.nava.database.StoredCopyRow
import io.github.sirtypeofficial.nava.model.LibraryRow

/**
 * Keeps the last Room copy list. A hide or unhide refilters that same list, so surviving
 * rows stay the same objects instead of being loaded again.
 */
internal class IncrementalVisible {
    private var seen = false
    private var lastAll: List<StoredCopyRow> = emptyList()
    private var lastHidden: List<HiddenItemEntity> = emptyList()
    private var lastVisible: List<StoredCopyRow> = emptyList()

    fun apply(all: List<StoredCopyRow>, hidden: List<HiddenItemEntity>): List<StoredCopyRow> {
        if (seen && all === lastAll && hidden == lastHidden) return lastVisible
        seen = true
        lastAll = all
        lastHidden = hidden
        lastVisible = if (hidden.isEmpty()) all else all.excluding(HiddenKeyIndex(hidden))
        return lastVisible
    }
}

/**
 * Builds [LibraryRow]s once. Later passes reuse a row when the underlying [StoredCopyRow] is the same object.
 */
internal class IncrementalLibraryRows {
    var materializations: Int = 0
        private set
    private var seen = false
    private var lastCopies: List<StoredCopyRow> = emptyList()
    private var lastRows: List<LibraryRow> = emptyList()

    fun apply(copies: List<StoredCopyRow>): List<LibraryRow> {
        if (seen && copies === lastCopies) return lastRows
        val next = ArrayList<LibraryRow>(copies.size)
        var cursor = 0
        for (copy in copies) {
            var found = -1
            var index = cursor
            while (index < lastCopies.size) {
                if (lastCopies[index] === copy) {
                    found = index
                    break
                }
                index++
            }
            if (found >= 0) {
                next.add(lastRows[found])
                cursor = found + 1
            } else {
                materializations++
                next.add(copy.toLibraryRow())
            }
        }
        seen = true
        lastCopies = copies
        lastRows = next
        return next
    }
}
