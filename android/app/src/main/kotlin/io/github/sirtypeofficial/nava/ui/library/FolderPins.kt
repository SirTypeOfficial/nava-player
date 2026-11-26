// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.library.normalizePinKey

/** A swipe to the RIGHT (physical, in both LTR and RTL) past [threshold] toggles the pin. Left does nothing. */
fun folderSwipeTogglesPin(totalX: Float, totalY: Float, threshold: Float): Boolean =
    totalX >= threshold && totalX > kotlin.math.abs(totalY)

/** Pinned folders first, in pin order; then every other folder in its current (sorted) order. */
fun pinnedFoldersFirst(folders: List<LibraryFolder>, pinnedKeys: List<String>): List<LibraryFolder> {
    if (pinnedKeys.isEmpty() || folders.isEmpty()) return folders
    val byKey = LinkedHashMap<String, LibraryFolder>()
    for (folder in folders) byKey.putIfAbsent(normalizePinKey(folder.path), folder)
    val pinned = ArrayList<LibraryFolder>()
    val used = HashSet<String>()
    for (key in pinnedKeys) {
        val normalized = normalizePinKey(key)
        val folder = byKey[normalized] ?: continue
        if (used.add(normalized)) pinned += folder
    }
    if (pinned.isEmpty()) return folders
    return pinned + folders.filter { normalizePinKey(it.path) !in used }
}

fun isFolderPinned(folder: LibraryFolder, pinnedKeys: Collection<String>): Boolean {
    val key = normalizePinKey(folder.path)
    return pinnedKeys.any { normalizePinKey(it) == key }
}
