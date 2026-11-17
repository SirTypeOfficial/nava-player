// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

enum class SourceKind { Telegram, TelegramDownloaded, MediaStore, Saf }

enum class AudioCodec { Mp3, Aac, Flac, Alac, Opus, Vorbis, Wav, Aiff, Unknown }

enum class ArtworkStage { None, Thumbnail, Embedded, Remote }

enum class SourceFilter { All, Telegram, OnDevice, Downloaded }

data class ArtworkRef(val key: String, val stage: ArtworkStage)

data class TrackCopy(
    val id: CopyId,
    val source: SourceKind,
    val accountScope: AccountId,
    val title: String,
    val artists: List<String>,
    val album: String?,
    val durationMs: Long,
    val bitrateBps: Int?,
    val codec: AudioCodec,
    val lossless: Boolean,
    val sizeBytes: Long?,
    val artwork: ArtworkRef?,
    val clusterId: ClusterId?,
    val addedAtEpochMs: Long,
)

sealed interface TrackLocator {
    data class Telegram(
        val accountId: AccountId,
        val chatId: Long,
        val messageId: Long,
        val remoteUniqueId: String,
        val remoteFileId: String,
        val fileName: String?,
        val mime: String?,
        val messageEpochSec: Long,
    ) : TrackLocator

    data class MediaStore(
        val volumeName: String,
        val mediaStoreId: Long,
        val displayPath: String,
        val sizeBytes: Long,
        val mtimeEpochMs: Long,
    ) : TrackLocator

    data class Saf(
        val documentUri: String,
        val displayPath: String,
        val sizeBytes: Long,
        val mtimeEpochMs: Long,
    ) : TrackLocator
}

data class LibraryRow(
    val copy: TrackCopy,
    val locatorSummary: String,
    val clusterSize: Int,
    val isPreferred: Boolean,
    val mediaStoreAlbumId: Long? = null,
    val mediaStoreId: Long? = null,
    val folder: String = "",
    val documentUri: String? = null,
    val albumLibraryId: String? = null,
    val artistLibraryId: String? = null,
)

data class Album(
    val id: AlbumId,
    val title: String,
    val artistName: String?,
    val year: Int?,
    val artwork: ArtworkRef?,
    val trackCount: Int,
    val mediaStoreAlbumId: Long? = null,
)

data class Artist(
    val id: ArtistId,
    val name: String,
    val albumCount: Int,
    val trackCount: Int,
)

data class PageCursor(val value: String)

data class Page<T>(val items: List<T>, val next: PageCursor?)
