// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import io.github.sirtypeofficial.nava.model.SourceKind
import kotlin.math.abs

/** How long a manual lyrics scroll holds auto-follow. */
const val LYRICS_FOLLOW_PAUSE_MS = 3_000L

/** Overflow on the Now Playing sheet. Go to folder is included when the song has a folder or chat. */
enum class PlayerMenuAction {
    SleepTimer,
    GoToAlbum,
    GoToArtist,
    GoToFolder,
    AddToPlaylist,
    Share,
    SpeedPitch,
}

/**
 * Finger movement in screen pixels. In left-to-right, a swipe left (negative x)
 * skips next and a swipe right skips previous. Right-to-left mirrors that.
 * A taller vertical move does not skip.
 */
fun artworkSkip(totalX: Float, totalY: Float, threshold: Float, rtl: Boolean): MiniSkip {
    if (abs(totalX) < threshold || abs(totalY) > abs(totalX)) return MiniSkip.None
    val toNext = if (rtl) totalX > 0f else totalX < 0f
    return if (toNext) MiniSkip.Next else MiniSkip.Previous
}

/** A downward drag that is more vertical than horizontal dismisses the sheet. */
fun dismissSheetByDrag(totalX: Float, totalY: Float, threshold: Float): Boolean =
    totalY >= threshold && abs(totalY) > abs(totalX)

fun lyricsPauseUntil(nowMs: Long): Long = nowMs + LYRICS_FOLLOW_PAUSE_MS

/** True when auto-follow should move the active line. [pausedUntilMs] of 0 never pauses. */
fun lyricsAutoFollow(nowMs: Long, pausedUntilMs: Long): Boolean = nowMs >= pausedUntilMs

/**
 * Scroll offset that places the active line about one third of the way down the viewport.
 * Negative offsets sit the item below the top of a lazy list.
 */
fun lyricAnchorOffset(viewportPx: Int): Int = if (viewportPx <= 0) 0 else -(viewportPx / 3)

fun playerMenuActions(canShare: Boolean, canGoToFolder: Boolean = false): List<PlayerMenuAction> = buildList {
    add(PlayerMenuAction.SleepTimer)
    add(PlayerMenuAction.GoToAlbum)
    add(PlayerMenuAction.GoToArtist)
    if (canGoToFolder) add(PlayerMenuAction.GoToFolder)
    add(PlayerMenuAction.AddToPlaylist)
    if (canShare) add(PlayerMenuAction.Share)
    add(PlayerMenuAction.SpeedPitch)
}

/** A phone file can be shared. A Telegram message that is not on disk cannot. */
fun canShareLocalFile(source: SourceKind, mediaStoreId: Long?, documentUri: String?): Boolean {
    if (source == SourceKind.Telegram) return false
    val hasStore = mediaStoreId != null && mediaStoreId != 0L
    return hasStore || !documentUri.isNullOrBlank()
}

/** System output panel. API 34 uses the media output panel; older releases use volume or sound settings. */
fun audioOutputAction(sdkInt: Int): String = when {
    sdkInt >= 34 -> "android.settings.panel.action.MEDIA_OUTPUT"
    sdkInt >= 29 -> "android.settings.panel.action.VOLUME"
    else -> "android.settings.SOUND_SETTINGS"
}
