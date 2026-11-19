// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.sirtypeofficial.nava.player.platform

import android.graphics.Bitmap
import android.net.Uri
import androidx.media3.common.util.BitmapLoader
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Pre-written acceptance test for item n1a (0.8.4): the notification / lock screen cover is the TRACK's own
 * cover (same source as the full player), keyed per track, never the album's. Agents must not edit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TrackArtworkTest {
    @Test
    fun twoSongsOfOneAlbumGetDifferentArtworkKeys() {
        val a = trackArtworkUri(mediaStoreId = 101L, albumId = 7L)
        val b = trackArtworkUri(mediaStoreId = 102L, albumId = 7L)
        assertEquals("nava-art://track/101?album=7", a)
        assertEquals("nava-art://track/102?album=7", b)
        assertNotEquals(a, b)
    }

    @Test
    fun albumArtIsOnlyTheFallbackWhenThereIsNoTrackId() {
        assertEquals("content://media/external/audio/albumart/7", trackArtworkUri(null, 7L))
        assertEquals("content://media/external/audio/albumart/7", trackArtworkUri(0L, 7L))
        assertEquals("nava-art://track/5", trackArtworkUri(5L, null))
        assertEquals("nava-art://track/5", trackArtworkUri(5L, 0L))
        assertNull(trackArtworkUri(null, null))
        assertNull(trackArtworkUri(-1L, -1L))
    }

    @Test
    fun artworkKeysRoundTripAndGarbageIsIgnored() {
        assertEquals(TrackArtRef(101L, 7L), parseTrackArtworkUri("nava-art://track/101?album=7"))
        assertEquals(TrackArtRef(5L, null), parseTrackArtworkUri("nava-art://track/5"))
        assertEquals(TrackArtRef(5L, null), parseTrackArtworkUri("nava-art://track/5?album=x"))
        assertNull(parseTrackArtworkUri(null))
        assertNull(parseTrackArtworkUri(""))
        assertNull(parseTrackArtworkUri("content://media/external/audio/albumart/7"))
        assertNull(parseTrackArtworkUri("nava-art://track/"))
        assertNull(parseTrackArtworkUri("nava-art://track/abc?album=7"))
        assertNull(parseTrackArtworkUri("nava-art://track/-3"))
    }

    @Test
    fun notificationBitmapKeepsTheOomGuard() {
        assertEquals(1, sessionArtSampleSize(512, 512, SESSION_ART_PX))
        assertEquals(4, sessionArtSampleSize(4000, 4000, SESSION_ART_PX))
        assertEquals(1, sessionArtSampleSize(0, 0, SESSION_ART_PX))
        val huge = sessionArtSampleSize(Int.MAX_VALUE, Int.MAX_VALUE, SESSION_ART_PX)
        val w = Int.MAX_VALUE.toLong() / huge
        assertTrue(w * w <= SESSION_ART_MAX_PIXELS)
        val wide = sessionArtSampleSize(200_000, 100, SESSION_ART_PX)
        assertTrue((200_000L / wide) * (100L / wide).coerceAtLeast(1L) <= SESSION_ART_MAX_PIXELS)
        assertNull(decodeSessionArt(null))
        assertNull(decodeSessionArt(ByteArray(0)))
        assertNull(decodeSessionArt(ByteArray(SESSION_ART_MAX_BYTES + 1)))
    }

    @Test
    fun loaderSendsOtherUrisToMedia3AndNeverCrashesOnAMissingTrack() {
        val context = RuntimeEnvironment.getApplication()
        val fallback = RecordingLoader()
        val loader = TrackArtworkBitmapLoader(context, fallback, MoreExecutors.newDirectExecutorService())
        loader.loadBitmap(Uri.parse("content://media/external/audio/albumart/7"))
        loader.loadBitmap(Uri.parse("file:///sdcard/Telegram/cover.jpg"))
        assertEquals(listOf("content://media/external/audio/albumart/7", "file:///sdcard/Telegram/cover.jpg"), fallback.loaded)
        val missing = loader.loadBitmap(Uri.parse("nava-art://track/999999?album=888888"))
        assertTrue(missing.isDone)
        assertTrue(runCatching { missing.get(5, TimeUnit.SECONDS) }.isFailure)
        assertTrue("track keys must not go to the album loader", fallback.loaded.size == 2)
    }

    private class RecordingLoader : BitmapLoader {
        val loaded = mutableListOf<String>()
        override fun supportsMimeType(mimeType: String): Boolean = true
        override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
            Futures.immediateFailedFuture(IllegalStateException("unused"))
        override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
            loaded += uri.toString()
            return Futures.immediateFailedFuture(IllegalStateException("fake"))
        }
    }
}
