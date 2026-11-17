// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.sirtypeofficial.nava.player.platform

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import io.github.sirtypeofficial.nava.model.DisplayMetadataNormalizer
import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET

data class PlaybackMetadata(
    val title: String?,
    val artist: String?,
    val albumTitle: String?,
    val albumArtist: String?,
    val durationMs: Long?,
    val artworkUri: String?,
)

/**
 * Title for a notification, lock screen, or Auto row.
 * A real title wins. Otherwise the file name. The raw media id is never used as the title.
 */
fun playbackTitle(title: String?, uri: String?, mediaId: String): String {
    val named = title?.trim().orEmpty()
    if (named.isNotEmpty() && named != mediaId) {
        val cleaned = DisplayMetadataNormalizer.clean(named)
        if (cleaned.isNotEmpty() && cleaned != mediaId) return cleaned
    }
    val file = fileStemFromUri(uri)
    if (file.isEmpty() || file == mediaId) return ""
    val parsed = DisplayMetadataNormalizer.fileCredit(file).title
    if (parsed.isNotEmpty() && parsed != mediaId) return parsed
    return file
}

fun fileStemFromUri(uri: String?): String {
    if (uri.isNullOrBlank()) return ""
    val path = uri.substringBefore('?').substringAfterLast('/').substringAfterLast(':')
    if (path.isBlank()) return ""
    val decoded = Uri.decode(path)
    val dot = decoded.lastIndexOf('.')
    return (if (dot > 0) decoded.substring(0, dot) else decoded).trim()
}

fun ClientItem.toPlaybackItem(
    unknownArtist: String = "Unknown artist",
    unknownAlbum: String = "Unknown album",
): MediaItem {
    val display = playbackTitle(title, uri, mediaId)
    val shown = DisplayMetadataNormalizer.present(title, artist, albumTitle, fileStemFromUri(uri))
    val artistName = shown.artist.takeIf { it.isNotBlank() && it != UNKNOWN_CREDIT_BUCKET } ?: unknownArtist
    val albumName = shown.album.takeIf { it.isNotBlank() && it != UNKNOWN_CREDIT_BUCKET } ?: unknownAlbum
    val metadata = MediaMetadata.Builder()
        .setTitle(display)
        .setDisplayTitle(display)
        .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
        .setArtist(artistName)
        .setAlbumTitle(albumName)
        .apply {
            DisplayMetadataNormalizer.clean(albumArtist).takeIf { it.isNotBlank() }?.let { setAlbumArtist(it) }
            if (durationMs != null && durationMs > 0L) setDurationMs(durationMs)
            artworkUri?.takeIf { it.isNotBlank() }?.let { setArtworkUri(Uri.parse(it)) }
        }
        .build()
    return MediaItem.Builder()
        .setMediaId(mediaId)
        .setUri(uri)
        .setMediaMetadata(metadata)
        .build()
}
