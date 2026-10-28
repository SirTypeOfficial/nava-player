// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun clampCrossfadeSeconds(seconds: Int): Int = seconds.coerceIn(0, 12)

/**
 * Equal-power fade. [progress] 0 is the start of the fade and 1 is the end.
 * Outgoing gain is cos(t * pi/2) and incoming gain is sin(t * pi/2), which keeps
 * perceived loudness steadier than a straight line. The player applies this as a
 * volume ramp on one playlist: the tail uses [outgoing], the head of a later item
 * uses [incoming]. Samples are not mixed, so crossfade off leaves gapless playback
 * on that same playlist.
 */
data class CrossfadeGains(val outgoing: Float, val incoming: Float)

fun equalPowerCrossfade(progress: Float): CrossfadeGains {
    val t = progress.coerceIn(0f, 1f)
    val angle = t * (PI / 2.0)
    return CrossfadeGains(cos(angle).toFloat(), sin(angle).toFloat())
}

fun sameAlbumContinuous(currentAlbum: String?, nextAlbum: String?): Boolean {
    val current = currentAlbum?.trim().orEmpty()
    val next = nextAlbum?.trim().orEmpty()
    return current.isNotEmpty() && current.equals(next, ignoreCase = true)
}

/**
 * Volume multiplier for one player. The head ramp runs only when [hasPrevious] is
 * true, so the first item does not fade in from silence. The tail is skipped when
 * the next item has the same non-blank album title (album-continuous playback).
 */
fun crossfadeMultiplier(
    positionMs: Long,
    durationMs: Long,
    fadeMs: Int,
    sameAlbumNext: Boolean,
    hasPrevious: Boolean,
): Float {
    if (fadeMs <= 0 || durationMs <= 0L || positionMs < 0L) return 1f
    val fade = fadeMs.toLong().coerceAtMost(durationMs / 2)
    if (fade <= 0L) return 1f
    val tailStart = durationMs - fade
    if (!sameAlbumNext && positionMs >= tailStart) {
        val progress = (positionMs - tailStart).toFloat() / fade.toFloat()
        return equalPowerCrossfade(progress).outgoing
    }
    if (hasPrevious && positionMs < fade) {
        val progress = positionMs.toFloat() / fade.toFloat()
        return equalPowerCrossfade(progress).incoming
    }
    return 1f
}

fun playbackVolume(
    settings: AudioSettings,
    tags: ReplayGainTags,
    positionMs: Long,
    durationMs: Long,
    currentAlbum: String?,
    nextAlbum: String?,
    hasPrevious: Boolean,
    previousAlbum: String? = null,
    measuredLufs: Double? = null,
): Float {
    val base = replayGainVolume(
        replayGainDb(
            mode = settings.replayGain,
            preampDb = settings.preampDb,
            preventClipping = settings.preventClipping,
            tags = tags,
            measuredLufs = measuredLufs,
            normalizeUntagged = settings.normalizeUntagged,
        ),
    )
    val fade = crossfadeMultiplier(
        positionMs = positionMs,
        durationMs = durationMs,
        fadeMs = settings.crossfadeSeconds * 1_000,
        sameAlbumNext = sameAlbumContinuous(currentAlbum, nextAlbum),
        // A head fade only follows a tail fade: skip it when the previous item is the same album.
        hasPrevious = hasPrevious && !sameAlbumContinuous(previousAlbum, currentAlbum),
    )
    return (base * fade).coerceIn(0f, 1f)
}
