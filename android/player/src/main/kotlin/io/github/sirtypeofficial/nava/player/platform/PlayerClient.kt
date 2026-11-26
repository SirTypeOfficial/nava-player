// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.NavaError

data class ClientItem(
    val mediaId: String,
    val uri: String,
    val title: String? = null,
    val artist: String? = null,
    val albumTitle: String? = null,
    val albumArtist: String? = null,
    val durationMs: Long? = null,
    val artworkUri: String? = null,
)

interface PlayerClient {
    val isPlaying: Boolean
    val positionMs: Long
    val durationMs: Long
    var error: NavaError?
    var listener: ((PlayerClient) -> Unit)?
    var onEnded: (() -> Unit)?

    /** Media3 moved to [mediaId]. [automatic] is true for an auto-advance (song ended), false for seeks/skips. */
    var onItemTransition: ((mediaId: String, automatic: Boolean) -> Unit)?
        get() = null
        set(@Suppress("UNUSED_PARAMETER") value) {}

    fun setTrack(mediaId: String, uri: String, playWhenReady: Boolean)
    fun setQueue(
        items: List<ClientItem>,
        startIndex: Int,
        playWhenReady: Boolean,
        startPositionMs: Long = 0L,
    )

    /**
     * Item to prepare after the current one, or null when playback should end
     * (autoplay off, stop-at-end, or repeat one). An id already in the queue is not inserted again.
     */
    fun setNext(item: ClientItem?)
    fun addMediaItem(index: Int, item: ClientItem)

    /** Drops one loaded item. The rest of the playlist stays where it is. */
    fun removeMediaItem(index: Int) {}

    fun seekToItem(index: Int, playWhenReady: Boolean)
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun stop()
    fun pollPosition(): Long
}
