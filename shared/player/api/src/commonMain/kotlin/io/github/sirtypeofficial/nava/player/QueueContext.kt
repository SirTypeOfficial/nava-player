// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

/**
 * Where a queue was started.
 * [Folder.pathId] is [FolderIds.hash], never a raw path.
 * [SearchResults.query] stays in memory for the session and is omitted from [persistedToken].
 */
sealed interface QueueContext {
    data class Library(val sort: String) : QueueContext
    data class Album(val albumId: String) : QueueContext
    data class Artist(val artistId: String) : QueueContext
    data class Folder(val pathId: String) : QueueContext
    data class SearchResults(val query: String) : QueueContext
    data class Playlist(val id: String) : QueueContext

    fun persistedToken(): String? = when (this) {
        is Library -> "library:$sort"
        is Album -> "album:$albumId"
        is Artist -> "artist:$artistId"
        is Folder -> "folder:$pathId"
        is SearchResults -> null
        is Playlist -> "playlist:$id"
    }
}

enum class NextUpRule {
    SameContext,
    SameFolder,
    SameAlbum,
    FileNameOrder,
    WholeLibrary,
    ;

    fun storageKey(): String = when (this) {
        SameContext -> "same_context"
        SameFolder -> "same_folder"
        SameAlbum -> "same_album"
        FileNameOrder -> "file_name"
        WholeLibrary -> "whole_library"
    }

    companion object {
        fun fromKey(value: String?): NextUpRule = entries.firstOrNull { it.storageKey() == value } ?: SameContext
    }
}

/** Stable id for a folder path. Callers pass this into [QueueContext.Folder]; the path itself is not stored. */
object FolderIds {
    fun hash(path: String): String {
        var hash = 0xcbf29ce484222325uL
        val prime = 0x100000001b3uL
        for (byte in path.encodeToByteArray()) {
            hash = hash xor byte.toUByte().toULong()
            hash *= prime
        }
        return hash.toString(16)
    }
}
