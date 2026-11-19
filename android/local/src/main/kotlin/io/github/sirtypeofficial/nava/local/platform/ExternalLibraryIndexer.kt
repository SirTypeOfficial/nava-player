// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import io.github.sirtypeofficial.nava.library.ExternalKnown
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.LocalCopyDraft
import io.github.sirtypeofficial.nava.local.EmbeddedTags
import io.github.sirtypeofficial.nava.model.MetadataSanitizer
import io.github.sirtypeofficial.nava.local.ExternalFingerprint
import io.github.sirtypeofficial.nava.local.FileEntry
import io.github.sirtypeofficial.nava.local.SyncReport
import io.github.sirtypeofficial.nava.local.isShizukuPlaybackUri
import io.github.sirtypeofficial.nava.local.mimeForMagic
import io.github.sirtypeofficial.nava.local.partitionExternalFiles
import io.github.sirtypeofficial.nava.local.shouldKeepExternalAudio
import io.github.sirtypeofficial.nava.local.sniffAudio
import io.github.sirtypeofficial.nava.model.AudioCodec
import java.io.FileDescriptor
import java.io.FileInputStream
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive

class ExternalLibraryIndexer(
    private val repository: LibraryRepository,
    private val sources: suspend () -> List<ExternalAudioSource>,
    private val context: Context? = null,
    private val minDurationMs: suspend () -> Long = { 30_000L },
    private val now: () -> Long = System::currentTimeMillis,
    private val readHead: (ExternalAudioSource, FileEntry) -> ByteArray = ::readDescriptorHead,
    private val readTags: (FileEntry) -> EmbeddedTags = { entry ->
        val current = context
        if (current == null) EmbeddedTags() else readEmbeddedTags(current, entry)
    },
    private val onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
) {
    suspend fun sync(): SyncReport {
        val available = sources()
        repository.retainExternalSources(SAF_SOURCE_PREFIX, available.map { it.sourceId }.toSet())
        var upserted = 0
        var removed = 0
        var kept = 0
        var failed = 0
        for (source in available) {
            coroutineContext.ensureActive()
            try {
            val known = repository.externalKnown(source.sourceId).associate { row ->
                row.documentUri to row.fingerprint()
            }
            val listed = source.listFiles(0L).toList()
            val plan = partitionExternalFiles(listed, known)
            val floor = minDurationMs()
            val changed = ArrayList<LocalCopyDraft>(plan.read.size)
            var seen = plan.unchanged.size
            for (entry in plan.read) {
                coroutineContext.ensureActive()
                seen++
                if (seen % PROGRESS_BATCH == 0) onProgress(seen, listed.size)
                val head = runCatching { readHead(source, entry) }.getOrDefault(ByteArray(0))
                val mime = entry.mimeType?.takeIf { it.isNotBlank() } ?: sniffAudio(head)?.let(::mimeForMagic)
                val tags = runCatching {
                    if (isShizukuPlaybackUri(entry.documentUri)) {
                        readTagsFromDescriptor(source, entry)
                    } else {
                        readTags(entry)
                    }
                }.getOrDefault(EmbeddedTags())
                val duration = tags.durationMs
                if (!shouldKeepExternalAudio(mime, head, duration, floor)) continue
                changed += entry.copy(mimeType = mime).toDraft(tags)
            }
            onProgress(seen, listed.size)
            val report = repository.replaceExternalScan(
                sourceId = source.sourceId,
                presentDocumentUris = listed.map { it.documentUri }.toSet(),
                changed = changed,
                nowEpochMs = now(),
            )
            upserted += report.upserted
            removed += report.removed
            kept += report.kept
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                failed++
                runCatching {
                    android.util.Log.w("NavaScan", "source ${source.sourceId} skipped: ${error.javaClass.simpleName}: ${error.message}")
                }
            }
        }
        return SyncReport(upserted = upserted, removed = removed, failed = failed, kept = kept)
    }

    private companion object {
        const val PROGRESS_BATCH = 200
        const val SAF_SOURCE_PREFIX = "saf:"
    }
}

private fun ExternalKnown.fingerprint() = ExternalFingerprint(documentUri, sizeBytes, lastModifiedMs)

private fun FileEntry.toDraft(tags: EmbeddedTags): LocalCopyDraft {
    val path = when {
        documentId.startsWith("/") -> documentId
        relativePath.isNotBlank() -> relativePath
        else -> displayName
    }
    val folder = path.substringBeforeLast('/', "").ifBlank { relativePath.substringBeforeLast('/', path) }
    return LocalCopyDraft(
        volumeName = "external",
        mediaStoreId = 0,
        title = tags.title.orEmpty(),
        artist = tags.artist,
        album = tags.album,
        durationMs = tags.durationMs,
        bitrateBps = null,
        codec = codecForMime(mimeType),
        lossless = mimeType.equals("audio/flac", ignoreCase = true) || mimeType.equals("audio/wav", ignoreCase = true),
        sizeBytes = sizeBytes,
        displayPath = path,
        mtimeEpochMs = lastModifiedMs,
        relativeFolder = folder.ifBlank { path },
        documentUri = documentUri,
        sourceId = sourceId,
        albumArtist = tags.albumArtist,
        trackNumber = tags.trackNumber,
        year = tags.year,
    )
}

private fun codecForMime(mime: String?): AudioCodec = when (mime?.lowercase()) {
    "audio/mpeg", "audio/mp3" -> AudioCodec.Mp3
    "audio/flac" -> AudioCodec.Flac
    "audio/opus" -> AudioCodec.Opus
    "audio/ogg", "audio/vorbis" -> AudioCodec.Vorbis
    "audio/wav", "audio/x-wav", "audio/wave" -> AudioCodec.Wav
    "audio/mp4", "audio/aac", "audio/aacp" -> AudioCodec.Aac
    else -> AudioCodec.Unknown
}

internal fun readDescriptorHead(source: ExternalAudioSource, entry: FileEntry): ByteArray {
    val descriptor = source.open(entry)
    return try {
        FileInputStream(descriptor.fileDescriptor).use { input ->
            val buffer = ByteArray(64)
            val read = input.read(buffer)
            if (read <= 0) ByteArray(0) else buffer.copyOf(read)
        }
    } finally {
        descriptor.close()
    }
}

internal fun readEmbeddedTags(descriptor: FileDescriptor): EmbeddedTags {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(descriptor)
        tagsFrom(retriever)
    } catch (_: Exception) {
        EmbeddedTags()
    } finally {
        runCatching { retriever.release() }
    }
}

internal fun readTagsFromDescriptor(source: ExternalAudioSource, entry: FileEntry): EmbeddedTags {
    val descriptor = source.open(entry)
    return try {
        readEmbeddedTags(descriptor.fileDescriptor)
    } finally {
        runCatching { descriptor.close() }
    }
}

internal fun readEmbeddedTags(context: Context, entry: FileEntry): EmbeddedTags {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, Uri.parse(entry.documentUri))
        tagsFrom(retriever)
    } catch (_: Exception) {
        EmbeddedTags()
    } finally {
        runCatching { retriever.release() }
    }
}

private fun tagsFrom(retriever: MediaMetadataRetriever): EmbeddedTags = EmbeddedTags(
    title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),
    artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST),
    albumArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST),
    album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM),
    trackNumber = MetadataSanitizer.trackNumber(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)),
    year = MetadataSanitizer.year(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)),
    durationMs = MetadataSanitizer.durationMs(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()),
)
