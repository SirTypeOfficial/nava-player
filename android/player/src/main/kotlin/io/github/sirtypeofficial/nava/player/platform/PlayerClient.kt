// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.NavaError

interface PlayerClient {
    val isPlaying: Boolean
    val positionMs: Long
    val durationMs: Long
    var error: NavaError?
    var listener: ((PlayerClient) -> Unit)?
    var onEnded: (() -> Unit)?

    fun setTrack(mediaId: String, uri: String, playWhenReady: Boolean)
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun stop()
}
