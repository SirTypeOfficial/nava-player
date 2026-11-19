// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/**
 * Tapping the media notification (or the lock-screen / Auto session) opens Nava on the full player.
 * The player module cannot see MainActivity, so the activity is named by class; MainActivity reads
 * EXTRA_OPEN_NOW_PLAYING (or the nava://nowplaying link) in onCreate and onNewIntent.
 */
const val MAIN_ACTIVITY_CLASS = "io.github.sirtypeofficial.nava.MainActivity"
const val NOW_PLAYING_LINK = "nava://nowplaying"
const val NOW_PLAYING_REQUEST_CODE = 0x4E50

fun nowPlayingLaunchIntent(context: Context): Intent =
    Intent(Intent.ACTION_MAIN).apply {
        setClassName(context.packageName, MAIN_ACTIVITY_CLASS)
        addCategory(Intent.CATEGORY_LAUNCHER)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_OPEN_NOW_PLAYING, true)
    }

fun nowPlayingSessionActivity(context: Context): PendingIntent =
    PendingIntent.getActivity(
        context,
        NOW_PLAYING_REQUEST_CODE,
        nowPlayingLaunchIntent(context),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

/** True when [intent] asks for the full player: the notification / widget extra or the nava://nowplaying link. */
fun isOpenNowPlayingIntent(intent: Intent?): Boolean {
    if (intent == null) return false
    if (runCatching { intent.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false) }.getOrDefault(false)) return true
    return intent.dataString?.trim()?.trimEnd('/')?.equals(NOW_PLAYING_LINK, ignoreCase = true) == true
}
