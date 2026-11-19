// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.widget

import io.github.sirtypeofficial.nava.player.platform.trackArtworkUri
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Pre-written acceptance test for item n1b (0.8.4): the widget reads the same per-track key as the
 * notification; a key for a track that is gone (or garbage) gives no bitmap and never throws. Agents must not edit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WidgetTrackArtworkTest {
    @Test
    fun perTrackKeyForAMissingTrackIsSafe() {
        val context = RuntimeEnvironment.getApplication()
        assertNull(decodeWidgetArtwork(context, trackArtworkUri(999_999L, 888_888L)))
        assertNull(decodeWidgetArtwork(context, "nava-art://track/abc"))
        assertNull(decodeWidgetArtwork(context, "nava-art://"))
        assertNull(decodeWidgetArtwork(context, null))
        assertNull(decodeWidgetArtwork(context, ""))
    }
}
