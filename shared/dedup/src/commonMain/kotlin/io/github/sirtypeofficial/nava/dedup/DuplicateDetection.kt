// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.dedup

import io.github.sirtypeofficial.nava.model.DisplayMetadataNormalizer
import io.github.sirtypeofficial.nava.model.TextFold

enum class EdgeLevel { L1, L2, L3, Manual }

enum class PreferenceRule {
    LocalOrDownloadedFirst,
    LosslessFirst,
    HigherBitrate,
    RicherTags,
    HigherSourcePriority,
    OlderFirst,
}

enum class HideMode { ShowAll, HideDuplicates }

data class PreferenceRules(
    val order: List<PreferenceRule> = DEFAULT_RULES,
    val preferNewestOnTie: Boolean = false,
)

data class DedupCopy(
    val id: String,
    val remoteUniqueId: String = "",
    val sizeBytes: Long? = null,
    val fastHash: String? = null,
    val title: String = "",
    val fileName: String? = null,
    val artists: List<String> = emptyList(),
    val durationMs: Long = 0,
    val downloadedOrLocal: Boolean = false,
    val lossless: Boolean = false,
    val bitrateBps: Int? = null,
    val tagScore: Int = 0,
    val priorityRank: Int = 0,
    val timeEpochMs: Long = 0,
    val clusterId: String? = null,
    val linkedCopyId: String? = null,
    val album: String? = null,
    val telegramLocal: Boolean = false,
)

data class DedupEdge(val lo: String, val hi: String, val level: EdgeLevel)

data class DedupCluster(
    val id: String,
    val memberIds: List<String>,
    val preferredId: String,
    val manualPreferred: Boolean,
    val level: EdgeLevel,
)

data class DedupInput(
    val copies: List<DedupCopy>,
    val forbiddenPairs: Set<Pair<String, String>> = emptySet(),
    val previousClusterByCopy: Map<String, String> = emptyMap(),
    val manualPreferred: Map<String, String> = emptyMap(),
    val rules: PreferenceRules = PreferenceRules(),
    val toleranceMs: Long = 2_000,
)

data class DedupResult(val clusters: List<DedupCluster>, val edges: List<DedupEdge>)

data class L3Key(val core: String, val keywords: Set<String>, val artist: String)

val DEFAULT_RULES: List<PreferenceRule> = listOf(
    PreferenceRule.LocalOrDownloadedFirst,
    PreferenceRule.LosslessFirst,
    PreferenceRule.HigherBitrate,
    PreferenceRule.RicherTags,
    PreferenceRule.HigherSourcePriority,
    PreferenceRule.OlderFirst,
)

private val VERSION = setOf(
    "remix", "live", "acoustic", "instrumental", "karaoke", "demo", "radio",
    "edit", "extended", "club", "piano", "cover", "sped", "slow", "nightcore",
    "reverb", "8d", "vip", "bootleg", "mashup", "unplugged", "orchestral",
)

private val NOISE = setOf(
    "official", "audio", "video", "lyric", "lyrics", "visualizer", "hd", "hq",
    "4k", "topic", "prod",
)

private val TRACK_OR_AUDIO = Regex("^track \\d+$|^audio \\d+$")

fun l3Key(copy: DedupCopy): L3Key {
    val shown = DisplayMetadataNormalizer.present(
        title = copy.title,
        artist = copy.artists.joinToString(" "),
        album = copy.album,
        fileName = copy.fileName,
    )
    val rawTitle = shown.title.ifBlank { fileStem(copy.fileName.orEmpty()) }
    val tokens = dropLeadingIndex(TextFold.tokens(rawTitle))
    val keywords = tokens.filter { it in VERSION }.toSet()
    val core = tokens.filter { it !in VERSION && it !in NOISE }.joinToString(" ")
    val artist = removeFeat(TextFold.tokens(shown.artist)).joinToString(" ")
    return L3Key(core, keywords, artist)
}

fun l3Compatible(a: DedupCopy, b: DedupCopy, toleranceMs: Long): Boolean {
    if (a.durationMs == 0L || b.durationMs == 0L) return false
    if (kotlin.math.abs(a.durationMs - b.durationMs) > toleranceMs) return false
    val left = l3Key(a)
    val right = l3Key(b)
    if (left.core.isEmpty() || left.core != right.core) return false
    if (left.keywords != right.keywords) return false
    if (left.artist.isEmpty() && right.artist.isEmpty()) {
        if (left.core.length < 4) return false
        if (TRACK_OR_AUDIO.matches(left.core)) return false
    } else if (left.artist != right.artist) {
        return false
    }
    return albumsCompatible(a.album, b.album)
}

fun rebuild(input: DedupInput, newClusterId: () -> String): DedupResult {
    val byId = input.copies.associateBy { it.id }
    val forbidden = input.forbiddenPairs.map { ordered(it.first, it.second) }.toSet()
    val linked = disconnectForbidden(linkEdges(input.copies, input.toleranceMs, forbidden), forbidden)
    val clusters = componentsOf(linked).map { members ->
        val id = reuseId(members, input.previousClusterByCopy) ?: newClusterId()
        val pinned = input.manualPreferred[id]?.takeIf { it in members }
        val chosen = choosePreferred(members.map { byId.getValue(it) }, input.rules, pinned)
        val level = linked
            .filter { it.lo in members && it.hi in members }
            .maxBy { strength(it.level) }
            .level
        DedupCluster(
            id = id,
            memberIds = members.sorted(),
            preferredId = chosen.first,
            manualPreferred = chosen.second,
            level = level,
        )
    }.sortedBy { it.id }
    val edges = linked.sortedWith(compareBy({ it.lo }, { it.hi }))
    return DedupResult(clusters, edges)
}

fun applyHide(rows: List<DedupCopy>, mode: HideMode, preferredByCluster: Map<String, String>): List<DedupCopy> {
    if (mode == HideMode.ShowAll) return rows
    return rows.filter { row ->
        val cluster = row.clusterId ?: return@filter true
        preferredByCluster[cluster] == row.id
    }
}

private fun linkEdges(copies: List<DedupCopy>, toleranceMs: Long, forbidden: Set<Pair<String, String>>): List<DedupEdge> {
    val best = linkedMapOf<Pair<String, String>, EdgeLevel>()
    fun add(a: String, b: String, level: EdgeLevel) {
        if (a == b) return
        val pair = ordered(a, b)
        if (pair in forbidden) return
        val existing = best[pair]
        if (existing == null || strength(level) > strength(existing)) best[pair] = level
    }
    copies.forEach { copy ->
        val link = copy.linkedCopyId?.takeIf { it.isNotBlank() } ?: return@forEach
        if (copies.any { it.id == link }) add(copy.id, link, EdgeLevel.L1)
    }
    copies.filter { it.remoteUniqueId.isNotEmpty() }
        .groupBy { it.remoteUniqueId }
        .values
        .forEach { group -> linkAll(group, EdgeLevel.L1, ::add) }
    copies.filter { (it.sizeBytes ?: 0L) > 0L && !it.fastHash.isNullOrEmpty() }
        .groupBy { it.sizeBytes to it.fastHash }
        .values
        .forEach { group -> linkAll(group, EdgeLevel.L2, ::add) }
    copies.groupBy { key ->
        val parsed = l3Key(key)
        parsed.artist to parsed.core
    }.forEach { (bucket, group) ->
        if (bucket.second.isEmpty() || group.size < 2) return@forEach
        for (left in 0 until group.size) {
            for (right in left + 1 until group.size) {
                val a = group[left]
                val b = group[right]
                if (l3Compatible(a, b, toleranceMs)) add(a.id, b.id, EdgeLevel.L3)
            }
        }
    }
    val localsBySize = copies
        .filter { it.remoteUniqueId.isEmpty() && it.downloadedOrLocal && (it.sizeBytes ?: 0L) > 0L }
        .groupBy { it.sizeBytes }
    copies.filter { it.remoteUniqueId.isNotEmpty() }.forEach { remote ->
        localsBySize[remote.sizeBytes].orEmpty().forEach { local ->
            if (sameSizeDurationTitle(remote, local, toleranceMs)) add(remote.id, local.id, EdgeLevel.L3)
        }
    }
    val locals = copies.filter { it.remoteUniqueId.isEmpty() }
    for (left in locals.indices) {
        for (right in left + 1 until locals.size) {
            val a = locals[left]
            val b = locals[right]
            if (!localDuplicate(a, b, toleranceMs)) continue
            val level = if (equalPositiveSize(a, b)) EdgeLevel.L2 else EdgeLevel.L3
            add(a.id, b.id, level)
        }
    }
    return best.map { (pair, level) -> DedupEdge(pair.first, pair.second, level) }
}

private fun localDuplicate(a: DedupCopy, b: DedupCopy, toleranceMs: Long): Boolean {
    if (a.durationMs == 0L || b.durationMs == 0L) return false
    if (kotlin.math.abs(a.durationMs - b.durationMs) > toleranceMs) return false
    if (!albumsCompatible(a.album, b.album)) return false
    val left = l3Key(a)
    val right = l3Key(b)
    if (left.artist != right.artist) return false
    val titles = left.core.isNotEmpty() && left.core == right.core && left.keywords == right.keywords
    if (titles) {
        if (left.artist.isEmpty() && left.core.length < 4) return false
        if (left.artist.isEmpty() && TRACK_OR_AUDIO.matches(left.core)) return false
        return true
    }
    return equalPositiveSize(a, b) && filenameTitle(a) && filenameTitle(b)
}

private fun albumsCompatible(leftAlbum: String?, rightAlbum: String?): Boolean {
    val left = TextFold.fold(DisplayMetadataNormalizer.clean(leftAlbum.orEmpty()))
    val right = TextFold.fold(DisplayMetadataNormalizer.clean(rightAlbum.orEmpty()))
    if (left.isEmpty() || right.isEmpty()) return true
    return left == right
}

private fun equalPositiveSize(a: DedupCopy, b: DedupCopy): Boolean {
    val left = a.sizeBytes ?: return false
    val right = b.sizeBytes ?: return false
    return left > 0L && left == right
}

private fun filenameTitle(copy: DedupCopy): Boolean {
    val stem = fileStem(copy.fileName.orEmpty())
    if (stem.isEmpty()) return false
    val title = DisplayMetadataNormalizer.clean(copy.title)
    val named = DisplayMetadataNormalizer.clean(stem)
    return title.isEmpty() || title.equals(named, ignoreCase = true)
}

private fun sameSizeDurationTitle(a: DedupCopy, b: DedupCopy, toleranceMs: Long): Boolean {
    val sizeA = a.sizeBytes ?: return false
    val sizeB = b.sizeBytes ?: return false
    if (sizeA <= 0L || sizeA != sizeB) return false
    if (a.durationMs == 0L || b.durationMs == 0L) return false
    if (kotlin.math.abs(a.durationMs - b.durationMs) > toleranceMs) return false
    val left = l3Key(a)
    val right = l3Key(b)
    return left.core.isNotEmpty() && left.core == right.core && left.keywords == right.keywords
}

private fun linkAll(group: List<DedupCopy>, level: EdgeLevel, add: (String, String, EdgeLevel) -> Unit) {
    for (left in 0 until group.size) {
        for (right in left + 1 until group.size) {
            add(group[left].id, group[right].id, level)
        }
    }
}

private fun disconnectForbidden(edges: List<DedupEdge>, forbidden: Set<Pair<String, String>>): List<DedupEdge> {
    if (forbidden.isEmpty()) return edges
    val current = edges.toMutableList()
    while (true) {
        val membership = componentByCopy(current)
        val blocked = forbidden.firstOrNull { (a, b) ->
            val left = membership[a]
            val right = membership[b]
            left != null && left == right
        } ?: return current
        val path = pathEdges(current, blocked.first, blocked.second) ?: return current
        val weakest = path.minWith(compareBy<DedupEdge>({ strength(it.level) }, { it.lo }, { it.hi }))
        current.remove(weakest)
    }
}

private fun pathEdges(edges: List<DedupEdge>, start: String, end: String): List<DedupEdge>? {
    val adjacent = mutableMapOf<String, MutableList<Pair<String, DedupEdge>>>()
    edges.forEach { edge ->
        adjacent.getOrPut(edge.lo) { mutableListOf() }.add(edge.hi to edge)
        adjacent.getOrPut(edge.hi) { mutableListOf() }.add(edge.lo to edge)
    }
    val previous = mutableMapOf<String, Pair<String, DedupEdge>>()
    val queue = ArrayDeque<String>()
    queue.add(start)
    while (queue.isNotEmpty()) {
        val node = queue.removeFirst()
        if (node == end) break
        for ((next, edge) in adjacent[node].orEmpty()) {
            if (next == start || previous.containsKey(next)) continue
            previous[next] = node to edge
            queue.add(next)
        }
    }
    if (end !in previous && start != end) return null
    val path = mutableListOf<DedupEdge>()
    var cursor = end
    while (cursor != start) {
        val step = previous[cursor] ?: return null
        path.add(step.second)
        cursor = step.first
    }
    return path
}

private fun componentsOf(edges: List<DedupEdge>): List<Set<String>> =
    componentByCopy(edges).entries.groupBy({ it.value }, { it.key }).values.map { it.toSet() }

private fun componentByCopy(edges: List<DedupEdge>): Map<String, String> {
    val parent = mutableMapOf<String, String>()
    fun find(id: String): String {
        parent.putIfAbsent(id, id)
        var cursor = id
        while (parent[cursor] != cursor) {
            val next = parent[cursor]!!
            parent[cursor] = parent[next] ?: next
            cursor = parent[cursor]!!
        }
        return cursor
    }
    fun union(a: String, b: String) {
        val left = find(a)
        val right = find(b)
        if (left == right) return
        if (left < right) parent[right] = left else parent[left] = right
    }
    edges.forEach { union(it.lo, it.hi) }
    return parent.keys.associateWith { find(it) }
}

private fun reuseId(component: Set<String>, previous: Map<String, String>): String? {
    val votes = component.mapNotNull { previous[it] }.groupingBy { it }.eachCount()
    if (votes.isEmpty()) return null
    val winner = votes.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).first()
    return if (winner.value * 2 >= component.size) winner.key else null
}

private fun choosePreferred(members: List<DedupCopy>, rules: PreferenceRules, pinned: String?): Pair<String, Boolean> {
    if (pinned != null && members.any { it.id == pinned }) return pinned to true
    val winner = members.reduce { left, right -> if (prefers(left, right, rules)) left else right }
    return winner.id to false
}

private fun prefers(left: DedupCopy, right: DedupCopy, rules: PreferenceRules): Boolean {
    if (left.downloadedOrLocal && right.downloadedOrLocal && left.telegramLocal != right.telegramLocal) {
        return left.telegramLocal
    }
    for (rule in rules.order) {
        val diff = compareRule(rule, left, right, rules.preferNewestOnTie)
        if (diff > 0) return true
        if (diff < 0) return false
    }
    return left.id <= right.id
}

private fun compareRule(rule: PreferenceRule, left: DedupCopy, right: DedupCopy, preferNewest: Boolean): Int =
    when (rule) {
        PreferenceRule.LocalOrDownloadedFirst -> flag(left.downloadedOrLocal, right.downloadedOrLocal)
        PreferenceRule.LosslessFirst -> flag(left.lossless, right.lossless)
        PreferenceRule.HigherBitrate -> when {
            left.bitrateBps == null && right.bitrateBps == null -> 0
            left.bitrateBps == null -> -1
            right.bitrateBps == null -> 1
            left.bitrateBps > right.bitrateBps -> 1
            left.bitrateBps < right.bitrateBps -> -1
            else -> 0
        }
        PreferenceRule.RicherTags -> left.tagScore.compareTo(right.tagScore)
        PreferenceRule.HigherSourcePriority -> left.priorityRank.compareTo(right.priorityRank)
        PreferenceRule.OlderFirst -> when {
            left.timeEpochMs == right.timeEpochMs -> 0
            preferNewest -> if (left.timeEpochMs > right.timeEpochMs) 1 else -1
            else -> if (left.timeEpochMs < right.timeEpochMs) 1 else -1
        }
    }

private fun flag(left: Boolean, right: Boolean): Int = when {
    left == right -> 0
    left -> 1
    else -> -1
}

private fun strength(level: EdgeLevel): Int = when (level) {
    EdgeLevel.L1 -> 3
    EdgeLevel.L2 -> 2
    EdgeLevel.L3 -> 1
    EdgeLevel.Manual -> 0
}

private fun ordered(a: String, b: String): Pair<String, String> = if (a <= b) a to b else b to a

private fun dropLeadingIndex(tokens: List<String>): List<String> {
    var index = 0
    while (index < tokens.size && tokens[index].length in 1..3 && tokens[index].all(Char::isDigit)) index++
    return tokens.drop(index)
}

private fun removeFeat(tokens: List<String>): List<String> {
    val cut = tokens.indexOfFirst { it == "feat" || it == "ft" || it == "featuring" }
    return if (cut < 0) tokens else tokens.take(cut)
}

private fun fileStem(name: String): String {
    val base = name.substringAfterLast('/').substringAfterLast('\\')
    val dot = base.lastIndexOf('.')
    return if (dot > 0) base.substring(0, dot) else base
}
