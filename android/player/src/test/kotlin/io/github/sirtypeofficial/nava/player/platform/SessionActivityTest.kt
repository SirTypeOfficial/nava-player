// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Pre-written acceptance test for item n2 (0.8.4): tapping the media notification opens MainActivity on the
 * full player, whether the app was closed, in the background or already open. Agents must not edit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SessionActivityTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun launchIntentTargetsMainActivityAndAsksForTheFullPlayer() {
        val intent = nowPlayingLaunchIntent(context)
        assertEquals(context.packageName, intent.component?.packageName)
        assertEquals("io.github.sirtypeofficial.nava.MainActivity", intent.component?.className)
        assertTrue(intent.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false))
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        assertTrue("reuse the running activity (onNewIntent)", intent.flags and Intent.FLAG_ACTIVITY_SINGLE_TOP != 0)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_CLEAR_TOP != 0)
        assertTrue(isOpenNowPlayingIntent(intent))
    }

    @Test
    fun sessionActivityIsAnImmutableActivityPendingIntent() {
        val pending = nowPlayingSessionActivity(context)
        val shadow = shadowOf(pending)
        assertTrue(shadow.isActivityIntent)
        assertTrue(shadow.flags and PendingIntent.FLAG_IMMUTABLE != 0)
        assertTrue(shadow.flags and PendingIntent.FLAG_UPDATE_CURRENT != 0)
        assertTrue(shadow.savedIntent.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false))
        assertEquals("io.github.sirtypeofficial.nava.MainActivity", shadow.savedIntent.component?.className)
    }

    @Test
    fun onlyNowPlayingIntentsOpenTheFullPlayer() {
        assertTrue(isOpenNowPlayingIntent(Intent(Intent.ACTION_VIEW, Uri.parse("nava://nowplaying"))))
        assertTrue(isOpenNowPlayingIntent(Intent(Intent.ACTION_VIEW, Uri.parse("nava://nowplaying/"))))
        assertFalse(isOpenNowPlayingIntent(null))
        assertFalse(isOpenNowPlayingIntent(Intent(Intent.ACTION_MAIN)))
        assertFalse(isOpenNowPlayingIntent(Intent(Intent.ACTION_VIEW, Uri.parse("nava://play/album/3"))))
        assertFalse(isOpenNowPlayingIntent(Intent().putExtra(EXTRA_OPEN_NOW_PLAYING, false)))
    }
}
