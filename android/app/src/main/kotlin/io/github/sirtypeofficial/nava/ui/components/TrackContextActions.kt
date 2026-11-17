// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.SourceKind

enum class TrackRowKind { Local, TelegramDownloaded, TelegramRemote }

enum class TrackContextAction {
    PlayNext,
    AddToQueue,
    AddToPlaylist,
    Favorite,
    Unfavorite,
    GoToAlbum,
    GoToArtist,
    GoToFolder,
    HideFromLibrary,
    Share,
    FileInfo,
    Remove,
    MoveUp,
    MoveDown,
}

data class TrackContextFacts(
    val kind: TrackRowKind,
    val favorite: Boolean,
    val hasAlbum: Boolean,
    val hasArtist: Boolean,
    val goToFolder: Boolean,
    val fromQueue: Boolean,
    val canMoveUp: Boolean = false,
    val canMoveDown: Boolean = false,
)

data class TrackFileFacts(
    val codec: AudioCodec = AudioCodec.Unknown,
    val bitrateBps: Int? = null,
    val sizeBytes: Long? = null,
    val location: String = "",
    val locationIsChat: Boolean = false,
    val source: SourceKind = SourceKind.MediaStore,
)

data class TrackContextExtra(
    val label: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

data class TrackContextRequest(
    val title: String,
    val artist: String,
    val copyId: String,
    val mediaStoreAlbumId: Long?,
    val mediaStoreId: Long?,
    val documentUri: String?,
    val filePath: String?,
    val facts: TrackContextFacts,
    val file: TrackFileFacts,
    val albumLibraryId: String?,
    val artistLibraryId: String?,
    val folder: String,
    val onPlayNext: () -> Unit,
    val onAddToQueue: () -> Unit,
    val onAddToPlaylist: (() -> Unit)?,
    val onFavorite: (() -> Unit)?,
    val onRemove: (() -> Unit)?,
    val onMoveUp: (() -> Unit)?,
    val onMoveDown: (() -> Unit)?,
    val extras: List<TrackContextExtra> = emptyList(),
)

fun SourceKind.trackRowKind(): TrackRowKind = when (this) {
    SourceKind.Telegram -> TrackRowKind.TelegramRemote
    SourceKind.TelegramDownloaded -> TrackRowKind.TelegramDownloaded
    SourceKind.MediaStore, SourceKind.Saf -> TrackRowKind.Local
}

/** Share needs a file on the phone. A Telegram message that is not downloaded stays off the list. */
fun trackContextActions(facts: TrackContextFacts): List<TrackContextAction> = buildList {
    add(TrackContextAction.PlayNext)
    add(TrackContextAction.AddToQueue)
    add(TrackContextAction.AddToPlaylist)
    add(if (facts.favorite) TrackContextAction.Unfavorite else TrackContextAction.Favorite)
    if (facts.hasAlbum) add(TrackContextAction.GoToAlbum)
    if (facts.hasArtist) add(TrackContextAction.GoToArtist)
    if (facts.goToFolder) add(TrackContextAction.GoToFolder)
    add(TrackContextAction.HideFromLibrary)
    if (facts.kind != TrackRowKind.TelegramRemote) add(TrackContextAction.Share)
    add(TrackContextAction.FileInfo)
    if (facts.fromQueue) {
        add(TrackContextAction.Remove)
        add(TrackContextAction.MoveUp)
        add(TrackContextAction.MoveDown)
    }
}

fun TrackContextAction.enabled(facts: TrackContextFacts): Boolean = when (this) {
    TrackContextAction.MoveUp -> facts.canMoveUp
    TrackContextAction.MoveDown -> facts.canMoveDown
    else -> true
}

fun AudioCodec.shortName(): String = when (this) {
    AudioCodec.Mp3 -> "MP3"
    AudioCodec.Aac -> "AAC"
    AudioCodec.Flac -> "FLAC"
    AudioCodec.Alac -> "ALAC"
    AudioCodec.Opus -> "Opus"
    AudioCodec.Vorbis -> "Vorbis"
    AudioCodec.Wav -> "WAV"
    AudioCodec.Aiff -> "AIFF"
    AudioCodec.Unknown -> ""
}

fun trackContextRequest(
    title: String,
    artist: String,
    copyId: String,
    kind: TrackRowKind,
    favorite: Boolean,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    mediaStoreAlbumId: Long? = null,
    mediaStoreId: Long? = null,
    documentUri: String? = null,
    filePath: String? = null,
    hasAlbum: Boolean = false,
    hasArtist: Boolean = false,
    fromQueue: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    file: TrackFileFacts = TrackFileFacts(),
    albumLibraryId: String? = null,
    artistLibraryId: String? = null,
    folder: String = "",
    onAddToPlaylist: (() -> Unit)? = null,
    onFavorite: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    extras: List<TrackContextExtra> = emptyList(),
): TrackContextRequest = TrackContextRequest(
    title = title,
    artist = artist,
    copyId = copyId,
    mediaStoreAlbumId = mediaStoreAlbumId,
    mediaStoreId = mediaStoreId,
    documentUri = documentUri,
    filePath = filePath,
    facts = TrackContextFacts(
        kind = kind,
        favorite = favorite,
        hasAlbum = hasAlbum,
        hasArtist = hasArtist,
        goToFolder = false,
        fromQueue = fromQueue,
        canMoveUp = canMoveUp,
        canMoveDown = canMoveDown,
    ),
    file = file,
    albumLibraryId = albumLibraryId,
    artistLibraryId = artistLibraryId,
    folder = folder,
    onPlayNext = onPlayNext,
    onAddToQueue = onAddToQueue,
    onAddToPlaylist = onAddToPlaylist,
    onFavorite = onFavorite,
    onRemove = onRemove,
    onMoveUp = onMoveUp,
    onMoveDown = onMoveDown,
    extras = extras,
)

fun LibraryRow.toContextRequest(
    favorite: Boolean,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: (() -> Unit)?,
    onFavorite: (() -> Unit)?,
): TrackContextRequest {
    val kind = copy.source.trackRowKind()
    val location = locatorSummary
    return trackContextRequest(
        title = copy.title,
        artist = copy.artists.joinToString(),
        copyId = copy.id.value,
        kind = kind,
        favorite = favorite,
        onPlayNext = onPlayNext,
        onAddToQueue = onAddToQueue,
        mediaStoreAlbumId = mediaStoreAlbumId,
        mediaStoreId = mediaStoreId,
        documentUri = documentUri,
        filePath = location.takeIf { kind != TrackRowKind.TelegramRemote && it.startsWith("/") },
        hasAlbum = !albumLibraryId.isNullOrBlank(),
        hasArtist = !artistLibraryId.isNullOrBlank(),
        file = TrackFileFacts(
            codec = copy.codec,
            bitrateBps = copy.bitrateBps,
            sizeBytes = copy.sizeBytes,
            location = location,
            locationIsChat = kind == TrackRowKind.TelegramRemote,
            source = copy.source,
        ),
        albumLibraryId = albumLibraryId,
        artistLibraryId = artistLibraryId,
        folder = folder,
        onAddToPlaylist = onAddToPlaylist,
        onFavorite = onFavorite,
    )
}
