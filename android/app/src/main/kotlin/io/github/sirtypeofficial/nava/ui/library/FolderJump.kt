// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import android.net.Uri
import io.github.sirtypeofficial.nava.library.HIDDEN_KIND_FOLDER
import io.github.sirtypeofficial.nava.library.HiddenItem
import io.github.sirtypeofficial.nava.library.LibraryQuery
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.normalizeHiddenFolder
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.normalizeFolder

enum class FolderJumpKind { Local, Telegram }

/**
 * One navigation argument: the folder key (relative path, or `chat:<id>` for a
 * Telegram message that is not on the phone) plus the copy id.
 */
data class FolderJumpArgument(
    val kind: FolderJumpKind,
    val folderKey: String,
    val copyId: String,
)

fun encodeFolderJump(argument: FolderJumpArgument): String {
    val kind = when (argument.kind) {
        FolderJumpKind.Local -> "l"
        FolderJumpKind.Telegram -> "t"
    }
    return kind + "." + encodePart(argument.folderKey) + "." + encodePart(argument.copyId)
}

fun decodeFolderJump(raw: String): FolderJumpArgument? {
    val parts = raw.split('.', limit = 3)
    if (parts.size != 3) return null
    val kind = when (parts[0]) {
        "l" -> FolderJumpKind.Local
        "t" -> FolderJumpKind.Telegram
        else -> return null
    }
    val key = decodePart(parts[1]) ?: return null
    val id = decodePart(parts[2]) ?: return null
    if (key.isEmpty() || id.isEmpty()) return null
    return FolderJumpArgument(kind, key, id)
}

fun goToFolderRoute(argument: FolderJumpArgument): String =
    "goto/${Uri.encode(encodeFolderJump(argument))}"

fun folderJumpFromRoute(segment: String): FolderJumpArgument? =
    decodeFolderJump(Uri.decode(segment))

/** Accepts either the encoded payload or the same payload after one `Uri.encode`. */
fun folderJumpArgument(raw: String): FolderJumpArgument? =
    decodeFolderJump(raw) ?: decodeFolderJump(Uri.decode(raw))

/**
 * A file on the phone opens its relative folder. A Telegram copy with no local
 * file opens the chat group. Anything we cannot place returns null.
 */
fun goToFolderTarget(copyId: String, remoteOnly: Boolean, folder: String): FolderJumpArgument? {
    if (copyId.isBlank()) return null
    if (remoteOnly) {
        val chat = telegramChatId(copyId) ?: return null
        return FolderJumpArgument(FolderJumpKind.Telegram, "chat:$chat", copyId)
    }
    val path = normalizeFolder(folder)
    if (path.isEmpty()) return null
    return FolderJumpArgument(FolderJumpKind.Local, path, copyId)
}

/** Chat id from `tg:<account>:<chat>:<message>`. */
fun telegramChatId(copyId: String): Long? {
    if (!copyId.startsWith("tg:")) return null
    val body = copyId.substring(3)
    val first = body.indexOf(':')
    if (first <= 0) return null
    val second = body.indexOf(':', first + 1)
    if (second <= first + 1) return null
    return body.substring(first + 1, second).toLongOrNull()
}

/** Hidden folders and Music-folders exclude rules block Go to folder. */
fun folderJumpBlocked(
    folder: String,
    hiddenFolders: Collection<String>,
    filter: LibraryScanFilter,
): Boolean {
    val key = normalizeHiddenFolder(folder)
    if (key.isEmpty()) return true
    val hidden = hiddenFolders.any { raw ->
        val hiddenKey = normalizeHiddenFolder(raw)
        hiddenKey.isNotEmpty() && (key == hiddenKey || key.startsWith("$hiddenKey/"))
    }
    if (hidden) return true
    return !folderVisible(key, filter)
}

fun hiddenFolderKeys(items: List<HiddenItem>): List<String> =
    items.filter { it.kind == HIDDEN_KIND_FOLDER }.map { it.key }

/**
 * True only when [targetIndex] is in the list and outside the visible range.
 * A list that has not been laid out (`firstVisible` < 0) stays hidden.
 */
fun showJumpToNowPlaying(targetIndex: Int?, firstVisible: Int, lastVisible: Int): Boolean {
    if (targetIndex == null || targetIndex < 0) return false
    if (firstVisible < 0 || lastVisible < firstVisible) return false
    return targetIndex < firstVisible || targetIndex > lastVisible
}

/** True when the whole row sits inside the viewport. A clipped title is not enough. */
fun rowFullyInView(offset: Int, size: Int, viewportStart: Int, viewportEnd: Int): Boolean {
    if (size <= 0 || viewportEnd <= viewportStart) return false
    return offset >= viewportStart && offset + size <= viewportEnd
}

fun indexOfOrderedCopy(ids: List<String>, copyId: String): Int? {
    val index = ids.indexOf(copyId)
    return index.takeIf { it >= 0 }
}

/**
 * Lazy-list index of [copyId] in an already sorted and filtered id list.
 * [headerBefore] is true when that song index has a section header item inserted before it.
 */
fun jumpListIndex(
    ids: List<String>,
    copyId: String,
    headerBefore: (Int) -> Boolean = { false },
): Int? {
    val song = indexOfOrderedCopy(ids, copyId) ?: return null
    return songIndexWithHeaders(song, headerBefore)
}

/** Song index plus one for each header inserted at or before that song. */
fun songIndexWithHeaders(songIndex: Int, headerBefore: (Int) -> Boolean = { false }): Int {
    var extra = 0
    for (index in 0..songIndex) {
        if (headerBefore(index)) extra++
    }
    return songIndex + extra
}

/** Position of [copyId] after [ordered], or null when the query does not contain it. */
suspend fun LibraryRepository.copyPosition(
    query: LibraryQuery,
    copyId: String,
    ordered: (List<io.github.sirtypeofficial.nava.model.LibraryRow>) -> List<io.github.sirtypeofficial.nava.model.LibraryRow> = { it },
): Int? = indexOfOrderedCopy(songIds(query, ordered).map { it.value }, copyId)

private const val HEX = "0123456789ABCDEF"

private fun encodePart(value: String): String = buildString {
    for (byte in value.encodeToByteArray()) {
        val bits = byte.toInt() and 0xFF
        append('%')
        append(HEX[bits ushr 4])
        append(HEX[bits and 0x0F])
    }
}

private fun decodePart(value: String): String? {
    if (value.isEmpty()) return ""
    if (value.length % 3 != 0) return null
    val out = ByteArray(value.length / 3)
    var index = 0
    var written = 0
    while (index < value.length) {
        if (value[index] != '%') return null
        val hi = hexValue(value[index + 1]) ?: return null
        val lo = hexValue(value[index + 2]) ?: return null
        out[written++] = ((hi shl 4) or lo).toByte()
        index += 3
    }
    return out.decodeToString()
}

private fun hexValue(char: Char): Int? = when (char) {
    in '0'..'9' -> char - '0'
    in 'A'..'F' -> char - 'A' + 10
    in 'a'..'f' -> char - 'a' + 10
    else -> null
}
