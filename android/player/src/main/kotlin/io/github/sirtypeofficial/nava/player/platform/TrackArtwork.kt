// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.sirtypeofficial.nava.player.platform

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import androidx.media3.common.util.BitmapLoader
import androidx.media3.datasource.DataSourceBitmapLoader
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.ListeningExecutorService
import com.google.common.util.concurrent.MoreExecutors
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.Executors

/**
 * Per-track artwork for the media session (notification, lock screen, Auto) and the widget.
 * The key is the track's own MediaStore id, so two songs of one album never share a cover.
 * Order: the track's embedded picture, then the album art, then nothing (same as the full player).
 */
const val TRACK_ART_SCHEME = "nava-art"
const val SESSION_ART_PX = 512
const val SESSION_ART_MAX_PIXELS: Long = 4_000_000L
const val SESSION_ART_MAX_BYTES: Int = 16 * 1024 * 1024

private const val TRACK_ART_PREFIX = "$TRACK_ART_SCHEME://track/"

data class TrackArtRef(val mediaStoreId: Long, val albumId: Long?)

fun trackArtworkUri(mediaStoreId: Long?, albumId: Long?): String? {
    val media = mediaStoreId?.takeIf { it > 0L } ?: return albumArtKey(albumId?.takeIf { it > 0L })
    val album = albumId?.takeIf { it > 0L }
    return if (album == null) "$TRACK_ART_PREFIX$media" else "$TRACK_ART_PREFIX$media?album=$album"
}

fun parseTrackArtworkUri(uri: String?): TrackArtRef? {
    val value = uri?.trim() ?: return null
    if (!value.startsWith(TRACK_ART_PREFIX)) return null
    val rest = value.removePrefix(TRACK_ART_PREFIX)
    val media = rest.substringBefore('?').toLongOrNull()?.takeIf { it > 0L } ?: return null
    val query = rest.substringAfter('?', "")
    val album = query.split('&')
        .firstOrNull { it.startsWith("album=") }
        ?.removePrefix("album=")
        ?.toLongOrNull()
        ?.takeIf { it > 0L }
    return TrackArtRef(media, album)
}

fun sessionArtSampleSize(width: Int, height: Int, edge: Int): Int {
    if (width <= 0 || height <= 0 || edge <= 0) return 1
    var sample = 1
    while (sample < (1 shl 30) && width / (sample * 2) >= edge && height / (sample * 2) >= edge) sample *= 2
    while (sample < (1 shl 30) && (width.toLong() / sample) * (height.toLong() / sample) > SESSION_ART_MAX_PIXELS) {
        sample *= 2
    }
    return sample
}

/** Decodes picture bytes downsampled to about [edge] px. Never throws, never decodes a huge bitmap. */
fun decodeSessionArt(bytes: ByteArray?, edge: Int = SESSION_ART_PX): Bitmap? {
    if (bytes == null || bytes.isEmpty() || bytes.size > SESSION_ART_MAX_BYTES) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sessionArtSampleSize(bounds.outWidth, bounds.outHeight, edge)
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    }
}

fun loadTrackArtBitmap(context: Context, uri: String?, edge: Int = SESSION_ART_PX): Bitmap? {
    val ref = parseTrackArtworkUri(uri) ?: return null
    return loadTrackArtBitmap(context, ref, edge)
}

fun loadTrackArtBitmap(context: Context, ref: TrackArtRef, edge: Int = SESSION_ART_PX): Bitmap? {
    embeddedArt(context, ref.mediaStoreId, edge)?.let { return it }
    val album = ref.albumId ?: return null
    return albumArt(context, album, edge)
}

private fun embeddedArt(context: Context, mediaStoreId: Long, edge: Int): Bitmap? {
    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaStoreId)
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        decodeSessionArt(retriever.embeddedPicture, edge)
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

private fun albumArt(context: Context, albumId: Long, edge: Int): Bitmap? {
    val uri = albumArtKey(albumId)?.let { Uri.parse(it) } ?: return null
    return try {
        context.contentResolver.openInputStream(uri)?.use { decodeSessionArt(readCapped(it), edge) }
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    }
}

private fun readCapped(input: InputStream): ByteArray? {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    var total = 0
    while (true) {
        val n = input.read(buffer)
        if (n < 0) break
        total += n
        if (total > SESSION_ART_MAX_BYTES) return null
        out.write(buffer, 0, n)
    }
    return out.toByteArray()
}

/**
 * Session bitmap loader: "nava-art://track/..." keys load the track's own cover (downsampled),
 * every other uri (Telegram images, plain album art) goes to Media3's loader.
 * Wrap it in CacheBitmapLoader: its single-entry cache is keyed by the uri, so it is per track.
 */
class TrackArtworkBitmapLoader(
    private val context: Context,
    private val fallback: BitmapLoader = DataSourceBitmapLoader(context),
    private val executor: ListeningExecutorService =
        MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor()),
) : BitmapLoader {
    override fun supportsMimeType(mimeType: String): Boolean = fallback.supportsMimeType(mimeType)

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = fallback.decodeBitmap(data)

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        val ref = parseTrackArtworkUri(uri.toString()) ?: return fallback.loadBitmap(uri)
        val app = context.applicationContext ?: context
        return executor.submit<Bitmap> {
            loadTrackArtBitmap(app, ref, SESSION_ART_PX) ?: throw IOException("no artwork for track ${ref.mediaStoreId}")
        }
    }
}
