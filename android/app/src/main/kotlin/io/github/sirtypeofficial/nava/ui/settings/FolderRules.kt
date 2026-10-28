// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.normalizeFolder

enum class FolderInclusion {
    Default,
    Included,
    Excluded,
}

enum class FolderListFilter {
    All,
    Included,
    Excluded,
}

data class KnownFolder(
    val path: String,
    val songCount: Int,
)

data class ShortFolderPath(
    val name: String,
    val parents: List<String>,
    val rootedAtInternalStorage: Boolean,
)

const val FOLDER_ELLIPSIS = "…"

private val INTERNAL_ROOTS = listOf(
    "storage/emulated/0",
    "sdcard",
    "mnt/sdcard",
)

fun shortenFolderPath(raw: String): ShortFolderPath {
    val normalized = normalizeFolder(raw)
    var rest = normalized
    var internal = false
    for (root in INTERNAL_ROOTS) {
        if (rest == root || rest.startsWith("$root/")) {
            rest = rest.removePrefix(root).trim('/')
            internal = true
            break
        }
    }
    if (rest.isEmpty()) {
        return ShortFolderPath(name = "", parents = emptyList(), rootedAtInternalStorage = internal)
    }
    val segments = rest.split('/').filter { it.isNotEmpty() }
    return ShortFolderPath(
        name = segments.last(),
        parents = if (segments.size <= 1) emptyList() else segments.dropLast(1),
        rootedAtInternalStorage = internal,
    )
}

/** At most [maxNamed] named segments. Longer parents keep the first, an ellipsis, and the tail. */
fun collapseParentSegments(parents: List<String>, internalLabel: String?, maxNamed: Int = 3): String {
    val all = buildList {
        if (!internalLabel.isNullOrEmpty()) add(internalLabel)
        addAll(parents)
    }
    if (all.isEmpty()) return ""
    val shown = if (all.size <= maxNamed) {
        all
    } else {
        listOf(all.first(), FOLDER_ELLIPSIS) + all.takeLast(maxNamed - 1)
    }
    return shown.joinToString("/")
}

fun folderDisplayName(path: ShortFolderPath, internalLabel: String): String = when {
    path.name.isNotEmpty() -> path.name
    path.rootedAtInternalStorage -> internalLabel
    else -> ""
}

/**
 * Row state is exact membership of this folder. Exclude wins when the same path is in both sets.
 * The scanner still applies ancestor rules; that is separate from the control on the row.
 */
fun inclusionOf(path: String, include: Set<String>, exclude: Set<String>): FolderInclusion {
    val key = normalizeFolder(path)
    if (key.isEmpty()) return FolderInclusion.Default
    if (exclude.any { normalizeFolder(it) == key }) return FolderInclusion.Excluded
    if (include.any { normalizeFolder(it) == key }) return FolderInclusion.Included
    return FolderInclusion.Default
}

fun cycleFolderInclusion(current: FolderInclusion): FolderInclusion = when (current) {
    FolderInclusion.Default -> FolderInclusion.Included
    FolderInclusion.Included -> FolderInclusion.Excluded
    FolderInclusion.Excluded -> FolderInclusion.Default
}

fun applyFolderInclusion(filter: LibraryScanFilter, folder: String, inclusion: FolderInclusion): LibraryScanFilter {
    val key = normalizeFolder(folder)
    if (key.isEmpty()) return filter
    val include = filter.includeFolders.map(::normalizeFolder).filter { it.isNotEmpty() }.toMutableSet()
    val exclude = filter.excludeFolders.map(::normalizeFolder).filter { it.isNotEmpty() }.toMutableSet()
    when (inclusion) {
        FolderInclusion.Default -> {
            include.remove(key)
            exclude.remove(key)
        }
        FolderInclusion.Included -> {
            include.add(key)
            exclude.remove(key)
        }
        FolderInclusion.Excluded -> {
            exclude.add(key)
            include.remove(key)
        }
    }
    return filter.copy(includeFolders = include, excludeFolders = exclude)
}

fun folderMatches(
    inclusion: FolderInclusion,
    filter: FolderListFilter,
    query: String,
    name: String,
    path: String,
): Boolean {
    val byState = when (filter) {
        FolderListFilter.All -> true
        FolderListFilter.Included -> inclusion == FolderInclusion.Included
        FolderListFilter.Excluded -> inclusion == FolderInclusion.Excluded
    }
    if (!byState) return false
    val needle = query.trim()
    if (needle.isEmpty()) return true
    return name.contains(needle, ignoreCase = true) || path.contains(needle, ignoreCase = true)
}

fun mergeKnownFolders(detected: List<KnownFolder>, extraPaths: Set<String>): List<KnownFolder> {
    val map = LinkedHashMap<String, KnownFolder>()
    for (folder in detected) {
        val key = normalizeFolder(folder.path)
        if (key.isEmpty()) continue
        val existing = map[key]
        map[key] = if (existing == null) {
            folder.copy(path = key)
        } else {
            existing.copy(songCount = existing.songCount + folder.songCount)
        }
    }
    for (raw in extraPaths) {
        val key = normalizeFolder(raw)
        if (key.isNotEmpty() && key !in map) map[key] = KnownFolder(key, 0)
    }
    return map.values.sortedBy { it.path }
}

data class FolderCounts(val all: Int, val included: Int, val excluded: Int)

fun countFolders(inclusions: List<FolderInclusion>): FolderCounts = FolderCounts(
    all = inclusions.size,
    included = inclusions.count { it == FolderInclusion.Included },
    excluded = inclusions.count { it == FolderInclusion.Excluded },
)
