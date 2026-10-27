// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.LocalCopyDraft
import io.github.sirtypeofficial.nava.local.MusicSource
import io.github.sirtypeofficial.nava.local.SourceAvailability
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.local.SyncReport
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.SourceKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class MediaStoreMusicSource(
    private val context: Context,
    private val repository: LibraryRepository,
    scope: CoroutineScope,
    private val minDurationMs: Long = 30_000,
    debounceMs: Long = 2_000,
    private val now: () -> Long = System::currentTimeMillis,
) : MusicSource {
    override val kind: SourceKind = SourceKind.MediaStore

    private val availabilityState = MutableStateFlow(SourceAvailability.Available)
    override val availability: StateFlow<SourceAvailability> = availabilityState.asStateFlow()

    private val changeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override fun changes(): Flow<Unit> = changeEvents.asSharedFlow()

    private val debounce = ObserverDebounce(scope, debounceMs) { sync(SyncReason.Observer) }
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            debounce.notifyChanged()
        }
    }
    private var observing = false

    fun start() {
        if (observing) return
        context.contentResolver.registerContentObserver(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            true,
            observer,
        )
        observing = true
    }

    fun stop() {
        if (!observing) return
        context.contentResolver.unregisterContentObserver(observer)
        debounce.cancel()
        observing = false
    }

    override suspend fun sync(reason: SyncReason): SyncReport {
        return try {
            val drafts = readTracks(context.contentResolver)
            val report = repository.replaceMediaStoreScan(drafts, generation(), now())
            availabilityState.value = if (drafts.isEmpty()) SourceAvailability.Empty else SourceAvailability.Available
            changeEvents.tryEmit(Unit)
            report
        } catch (error: SecurityException) {
            availabilityState.value = SourceAvailability.PermissionMissing
            SyncReport(0, 0, failed = 1)
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            availabilityState.value = SourceAvailability.Failed
            SyncReport(0, 0, failed = 1)
        }
    }

    private fun readTracks(resolver: ContentResolver): List<LocalCopyDraft> {
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            add(MediaStore.Audio.Media.DATA)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.IS_MUSIC)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(MediaStore.Audio.Media.VOLUME_NAME)
        }.toTypedArray()
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val args = arrayOf(minDurationMs.toString())
        val drafts = mutableListOf<LocalCopyDraft>()
        resolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            args,
            null,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val modifiedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
            val musicCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC)
            val volumeCol = cursor.getColumnIndex(MediaStore.Audio.Media.VOLUME_NAME)
            while (cursor.moveToNext()) {
                val isMusic = if (musicCol >= 0) cursor.getInt(musicCol) else 1
                val duration = cursor.getLong(durationCol)
                if (isMusic == 0 || duration < minDurationMs) continue
                val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                val codec = codecFor(mime)
                val volume = if (volumeCol >= 0) cursor.getString(volumeCol) else null
                drafts += LocalCopyDraft(
                    volumeName = volume?.ifBlank { null } ?: "external",
                    mediaStoreId = cursor.getLong(idCol),
                    title = cursor.getString(titleCol).orEmpty(),
                    artist = cursor.getString(artistCol),
                    album = cursor.getString(albumCol),
                    durationMs = duration,
                    bitrateBps = null,
                    codec = codec,
                    lossless = codec == AudioCodec.Flac || codec == AudioCodec.Alac || codec == AudioCodec.Wav || codec == AudioCodec.Aiff,
                    sizeBytes = cursor.getLong(sizeCol),
                    displayPath = path,
                    mtimeEpochMs = cursor.getLong(modifiedCol) * 1_000,
                    relativeFolder = path.substringBeforeLast('/', ""),
                    mediaStoreAlbumId = if (albumIdCol >= 0 && !cursor.isNull(albumIdCol)) cursor.getLong(albumIdCol) else null,
                )
            }
        }
        return drafts
    }

    private fun generation(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                return MediaStore.getGeneration(context, MediaStore.VOLUME_EXTERNAL).toString()
            } catch (_: RuntimeException) {
                // Older test doubles do not implement generation.
            }
        }
        return "legacy:${now()}"
    }
}

internal fun codecFor(mime: String?): AudioCodec = when (mime?.lowercase()) {
    "audio/mpeg", "audio/mp3" -> AudioCodec.Mp3
    "audio/mp4", "audio/aac", "audio/m4a" -> AudioCodec.Aac
    "audio/flac" -> AudioCodec.Flac
    "audio/wav", "audio/x-wav" -> AudioCodec.Wav
    "audio/ogg", "audio/vorbis" -> AudioCodec.Vorbis
    "audio/opus" -> AudioCodec.Opus
    "audio/alac" -> AudioCodec.Alac
    "audio/aiff", "audio/x-aiff" -> AudioCodec.Aiff
    else -> AudioCodec.Unknown
}
