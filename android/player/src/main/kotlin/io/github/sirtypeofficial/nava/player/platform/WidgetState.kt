// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.mediaCreditOrNull

const val ACTION_WIDGET_RESUME = "io.github.sirtypeofficial.nava.widget.RESUME"
const val ACTION_WIDGET_REFRESH = "io.github.sirtypeofficial.nava.widget.REFRESH"
const val EXTRA_OPEN_NOW_PLAYING = "io.github.sirtypeofficial.nava.OPEN_NOW_PLAYING"

const val WIDGET_TEXT_MAX = 48
const val WIDGET_MIN_PUSH_INTERVAL_MS = 400L
const val WIDGET_ART_PX = 128

data class WidgetPlayback(
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val hasMedia: Boolean,
    val artworkKey: String?,
) {
    companion object {
        val Empty = WidgetPlayback(
            title = "",
            artist = "",
            isPlaying = false,
            hasMedia = false,
            artworkKey = null,
        )
    }
}

data class WidgetState(
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val hasMedia: Boolean,
    val artworkKey: String?,
) {
    companion object {
        val Empty = WidgetState(
            title = "",
            artist = "",
            isPlaying = false,
            hasMedia = false,
            artworkKey = null,
        )
    }
}

fun widgetTitle(libraryTitle: String?, metadataTitle: String?, mediaId: String): String {
    val library = libraryTitle?.trim().orEmpty()
    if (library.isNotEmpty()) return library
    val meta = metadataTitle?.trim().orEmpty()
    if (meta.isNotEmpty() && meta != mediaId) return meta
    return ""
}

fun widgetArtist(libraryArtist: String?, metadataArtist: String?): String {
    mediaCreditOrNull(libraryArtist)?.let { return it }
    return mediaCreditOrNull(metadataArtist).orEmpty()
}

fun albumArtKey(albumId: Long?): String? {
    if (albumId == null || albumId <= 0L) return null
    return "content://media/external/audio/albumart/$albumId"
}

fun truncateWidgetText(text: String, maxChars: Int): String {
    if (maxChars <= 0) return ""
    if (text.codePointCount(0, text.length) <= maxChars) return text
    val end = text.offsetByCodePoints(0, maxChars)
    return text.substring(0, end).trimEnd() + "…"
}

fun mapWidgetState(input: WidgetPlayback, maxChars: Int = WIDGET_TEXT_MAX): WidgetState {
    if (!input.hasMedia) return WidgetState.Empty
    return WidgetState(
        title = truncateWidgetText(input.title.trim(), maxChars),
        artist = truncateWidgetText(input.artist.trim(), maxChars),
        isPlaying = input.isPlaying,
        hasMedia = true,
        artworkKey = input.artworkKey?.trim()?.takeIf { it.isNotEmpty() },
    )
}

/**
 * Identical snapshots never push. Play/pause and empty-to-media changes push
 * immediately. Title, artist, and artwork wait for [minIntervalMs].
 */
fun shouldPushWidget(
    previous: WidgetState?,
    next: WidgetState,
    elapsedSinceLastMs: Long,
    minIntervalMs: Long = WIDGET_MIN_PUSH_INTERVAL_MS,
    force: Boolean = false,
): Boolean {
    if (force) return true
    if (previous == next) return false
    if (previous == null) return true
    if (previous.isPlaying != next.isPlaying || previous.hasMedia != next.hasMedia) return true
    return elapsedSinceLastMs >= minIntervalMs
}

fun widgetSampleSize(width: Int, height: Int, targetPx: Int = WIDGET_ART_PX): Int {
    if (width <= 0 || height <= 0 || targetPx <= 0) return 1
    var sample = 1
    var w = width
    var h = height
    while (w / 2 >= targetPx && h / 2 >= targetPx) {
        w /= 2
        h /= 2
        sample *= 2
    }
    return sample
}
