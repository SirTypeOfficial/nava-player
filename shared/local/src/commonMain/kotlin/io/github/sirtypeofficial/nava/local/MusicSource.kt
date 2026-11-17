// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.model.TrackLocator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class SyncReason { ColdStart, UserRefresh, Observer, AfterPermission }

data class SyncReport(
    val upserted: Int,
    val removed: Int,
    val failed: Int,
    val kept: Int = upserted,
)

enum class SourceAvailability { Available, PermissionMissing, Empty, Failed }

sealed interface ScanProgress {
    data object Idle : ScanProgress

    data class Scanning(val phase: Int, val done: Int, val total: Int) : ScanProgress
}

interface MusicSource {
    val kind: SourceKind
    val availability: StateFlow<SourceAvailability>
    val scanProgress: StateFlow<ScanProgress>
    suspend fun sync(reason: SyncReason): SyncReport
    fun changes(): Flow<Unit>
}

data class AudioTags(
    val title: String?,
    val artist: String?,
    val albumArtist: String?,
    val album: String?,
    val trackNumber: Int?,
    val discNumber: Int?,
    val year: Int?,
    val genre: String?,
    val durationMs: Long?,
    val bitrateBps: Int?,
    val codec: AudioCodec,
    val artworkBytes: ByteArray?,
    val hasEmbeddedLyrics: Boolean,
)

interface TagReader {
    suspend fun read(locator: TrackLocator): AudioTags?
}
