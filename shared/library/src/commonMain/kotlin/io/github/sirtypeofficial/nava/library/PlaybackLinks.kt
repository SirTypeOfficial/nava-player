// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.LibraryDao
import io.github.sirtypeofficial.nava.database.PinnedFolderDao
import io.github.sirtypeofficial.nava.database.PlaylistDao
import kotlinx.coroutines.flow.first

sealed interface PlaybackLink {
    val play: Boolean

    data class Folder(val key: String, override val play: Boolean) : PlaybackLink

    data class Playlist(val id: String, override val play: Boolean) : PlaybackLink
}

sealed interface ResolvedPlayback {
    val play: Boolean

    data class LocalFolder(val key: String, override val play: Boolean) : ResolvedPlayback

    data class TelegramGroup(val key: String, override val play: Boolean) : ResolvedPlayback

    data class Playlist(val id: String, override val play: Boolean) : ResolvedPlayback
}

data class PlaybackTargets(
    val localFolders: Set<String>,
    val telegramGroups: Set<String>,
    val playlistIds: Set<String>,
    val pinnedKinds: Map<String, PinnedFolderKind>,
)

fun folderShortcutUri(key: String): String = "nava://folder/${encodeShortcutComponent(key)}?play=1"

fun playlistShortcutUri(id: String): String = "nava://playlist/${encodeShortcutComponent(id)}?play=1"

fun parsePlaybackLink(raw: String): PlaybackLink? {
    val text = raw.trim()
    if (!text.startsWith("nava://")) return null
    val rest = text.removePrefix("nava://")
    val queryAt = rest.indexOf('?')
    val path = if (queryAt >= 0) rest.substring(0, queryAt) else rest
    val query = if (queryAt >= 0) rest.substring(queryAt + 1) else ""
    val slash = path.indexOf('/')
    if (slash <= 0) return null
    val host = path.substring(0, slash)
    val key = decodeShortcutComponent(path.substring(slash + 1))
    if (key.isEmpty()) return null
    val play = query.split('&').any { part ->
        val name = part.substringBefore('=')
        val value = part.substringAfter('=', "")
        name == "play" && value == "1"
    }
    return when (host) {
        "folder" -> PlaybackLink.Folder(key, play)
        "playlist" -> PlaybackLink.Playlist(key, play)
        else -> null
    }
}

/**
 * A key that is not a library folder, Telegram group, user playlist, or stored pin is ignored.
 * There is no exported view filter for `nava://`; shortcuts carry an explicit intent.
 */
fun resolvePlaybackLink(link: PlaybackLink, targets: PlaybackTargets): ResolvedPlayback? = when (link) {
    is PlaybackLink.Folder -> when {
        link.key in targets.telegramGroups || targets.pinnedKinds[link.key] == PinnedFolderKind.TelegramGroup ->
            ResolvedPlayback.TelegramGroup(link.key, link.play)
        link.key in targets.localFolders || targets.pinnedKinds[link.key] == PinnedFolderKind.Local ->
            ResolvedPlayback.LocalFolder(link.key, link.play)
        else -> null
    }
    is PlaybackLink.Playlist ->
        if (link.id in targets.playlistIds) ResolvedPlayback.Playlist(link.id, link.play) else null
}

class PlaybackCatalog(
    private val library: LibraryDao,
    private val playlists: PlaylistDao,
    private val pinned: PinnedFolderDao,
) {
    suspend fun targets(): PlaybackTargets {
        val copies = library.observeCopies().first()
        val folders = copies.map { normalizePinKey(it.relativeFolder) }.filter { it.isNotEmpty() }.toSet()
        val groups = telegramGroups(copies, copies, emptyMap()).map { it.id }.toSet()
        val lists = playlists.observePlaylists().first().map { it.id }.toSet()
        val kinds = pinned.all().mapNotNull { row ->
            PinnedFolderKind.fromStorage(row.kind)?.let { row.folderKey to it }
        }.toMap()
        return PlaybackTargets(folders, groups, lists, kinds)
    }
}

internal fun encodeShortcutComponent(value: String): String = buildString {
    for (byte in value.encodeToByteArray()) {
        val bits = byte.toInt() and 0xFF
        val ch = bits.toChar()
        if (ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9' || ch == '-' || ch == '.' || ch == '_' || ch == '~') {
            append(ch)
        } else {
            append('%')
            append("0123456789ABCDEF"[bits ushr 4])
            append("0123456789ABCDEF"[bits and 0xF])
        }
    }
}

internal fun decodeShortcutComponent(value: String): String {
    val out = ArrayList<Byte>(value.length)
    var index = 0
    while (index < value.length) {
        val ch = value[index]
        if (ch == '%' && index + 2 < value.length) {
            val bits = value.substring(index + 1, index + 3).toIntOrNull(16)
            if (bits == null) {
                appendUtf8(out, ch)
                index++
            } else {
                out.add(bits.toByte())
                index += 3
            }
        } else if (ch == '+') {
            out.add(' '.code.toByte())
            index++
        } else {
            appendUtf8(out, ch)
            index++
        }
    }
    return out.toByteArray().decodeToString()
}

private fun appendUtf8(out: ArrayList<Byte>, ch: Char) {
    for (byte in ch.toString().encodeToByteArray()) out.add(byte)
}
