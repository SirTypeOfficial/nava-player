// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.request.Options
import io.github.sirtypeofficial.nava.model.NavaDiagnostics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Row covers stay near this edge when the caller has not measured a size yet. */
internal const val ARTWORK_ROW_PX = 192

/** Full player and wide headers stop here so one cover cannot decode a multi-megapixel bitmap. */
internal const val ARTWORK_MAX_PX = 512
internal const val MAX_DECODE_PIXELS: Long = 4_000_000L
internal const val MAX_EMBEDDED_ART_BYTES: Int = 16 * 1024 * 1024

data class SongArtwork(
    val mediaStoreId: Long?,
    val albumId: Long?,
    val edgePx: Int,
)

/**
 * Pixel edge for one cover. Zero or negative means the row default.
 * Larger targets, including the full player, never exceed [ARTWORK_MAX_PX].
 */
internal fun artworkDecodeEdge(targetPx: Int): Int = when {
    targetPx <= 0 -> ARTWORK_ROW_PX
    else -> targetPx.coerceAtMost(ARTWORK_MAX_PX)
}

/** Artwork to decode for a row or header. Null when the song or album has no cover id. */
internal fun rowArtworkRequest(albumId: Long?, mediaStoreId: Long?, edgePx: Int = ARTWORK_ROW_PX): SongArtwork? {
    val media = mediaStoreId?.takeIf { it != 0L }
    val album = albumId?.takeIf { it != 0L }
    if (media == null && album == null) return null
    return SongArtwork(mediaStoreId = media, albumId = album, edgePx = artworkDecodeEdge(edgePx))
}

internal fun songArtworkCacheKey(mediaStoreId: Long?, albumId: Long?, edgePx: Int): String =
    "nava-art:${mediaStoreId ?: 0}:${albumId ?: 0}:${artworkDecodeEdge(edgePx)}"

internal class SongArtworkFetcher(
    private val data: SongArtwork,
    private val context: Context,
) : Fetcher {
    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        val bitmap = load() ?: return@withContext null
        ImageFetchResult(
            image = bitmap.asImage(),
            isSampled = true,
            dataSource = DataSource.DISK,
        )
    }

    internal fun load(): Bitmap? {
        val mediaId = data.mediaStoreId?.takeIf { it != 0L }
        val albumId = data.albumId?.takeIf { it != 0L }
        val edge = artworkDecodeEdge(data.edgePx)
        if (mediaId != null) {
            embedded(mediaId, edge)?.let { return it }
            if (Build.VERSION.SDK_INT >= 29) {
                thumbnail(mediaId, edge)?.let { return it }
            }
        }
        if (albumId != null) {
            albumArt(albumId, edge)?.let { return it }
        }
        return null
    }

    private fun embedded(mediaId: Long, edge: Int): Bitmap? {
        val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId)
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.embeddedPicture?.let { decodeSampled(it, edge) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: OutOfMemoryError) {
            NavaDiagnostics.error("COV01", "cover too large to decode")
            return null
        } catch (e: Exception) {
            NavaDiagnostics.warn("COV02", "embedded cover unreadable: ${e.javaClass.simpleName}")
            return null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun thumbnail(mediaId: Long, edge: Int): Bitmap? {
        if (Build.VERSION.SDK_INT < 29) return null
        val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId)
        return try {
            val bitmap = context.contentResolver.loadThumbnail(uri, Size(edge, edge), null)
            if (bitmap.config == Bitmap.Config.HARDWARE) bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return null
        }
    }

    private fun albumArt(albumId: Long, edge: Int): Bitmap? {
        val uri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bytes = input.readBytes()
                if (bytes.isEmpty()) null else decodeSampled(bytes, edge)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: OutOfMemoryError) {
            NavaDiagnostics.error("COV01", "cover too large to decode")
            return null
        } catch (_: Exception) {
            return null
        }
    }

    class Factory : Fetcher.Factory<SongArtwork> {
        override fun create(data: SongArtwork, options: Options, imageLoader: ImageLoader): Fetcher? {
            val media = data.mediaStoreId ?: 0L
            val album = data.albumId ?: 0L
            if (media == 0L && album == 0L) return null
            return SongArtworkFetcher(data, options.context)
        }
    }
}

internal fun decodeSampled(bytes: ByteArray, edge: Int): Bitmap? {
    if (!artworkBytesAllowed(bytes.size)) return null
    try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val sample = artworkSampleSize(bounds.outWidth, bounds.outHeight, edge)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    } catch (_: OutOfMemoryError) {
        return null
    } catch (_: IllegalArgumentException) {
        return null
    }
}

internal fun artworkSampleSize(width: Int, height: Int, edge: Int): Int {
    if (width <= 0 || height <= 0 || edge <= 0) return 1
    var sample = 1
    while (sample < (1 shl 30) && width / (sample * 2) >= edge && height / (sample * 2) >= edge) sample *= 2
    while (sample < (1 shl 30) && (width.toLong() / sample) * (height.toLong() / sample) > MAX_DECODE_PIXELS) sample *= 2
    return sample
}

internal fun artworkBytesAllowed(size: Int): Boolean = size in 1..MAX_EMBEDDED_ART_BYTES
