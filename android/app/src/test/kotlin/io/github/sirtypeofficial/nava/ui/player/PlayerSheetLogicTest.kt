// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import io.github.sirtypeofficial.nava.model.SourceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerSheetLogicTest {
    private val threshold = 64f

    @Test
    fun artworkSwipeLeftIsNextAndRightToLeftMirrorsIt() {
        assertEquals(MiniSkip.Next, artworkSkip(-threshold, 0f, threshold, rtl = false))
        assertEquals(MiniSkip.Previous, artworkSkip(threshold, 0f, threshold, rtl = false))
        assertEquals(MiniSkip.Next, artworkSkip(threshold, 0f, threshold, rtl = true))
        assertEquals(MiniSkip.Previous, artworkSkip(-threshold, 0f, threshold, rtl = true))
    }

    @Test
    fun shortOrVerticalArtworkDragsDoNotSkip() {
        assertEquals(MiniSkip.None, artworkSkip(-(threshold - 1f), 0f, threshold, rtl = false))
        assertEquals(MiniSkip.None, artworkSkip(-80f, 100f, threshold, rtl = false))
        assertEquals(MiniSkip.None, artworkSkip(80f, -100f, threshold, rtl = true))
    }

    @Test
    fun downwardDragDismissesTheSheet() {
        assertTrue(dismissSheetByDrag(0f, threshold, threshold))
        assertFalse(dismissSheetByDrag(0f, threshold - 1f, threshold))
        assertFalse(dismissSheetByDrag(80f, 40f, threshold))
    }

    @Test
    fun userScrollPausesAutoFollowForThreeSeconds() {
        val now = 10_000L
        val until = lyricsPauseUntil(now)
        assertEquals(now + LYRICS_FOLLOW_PAUSE_MS, until)
        assertFalse(lyricsAutoFollow(now, until))
        assertFalse(lyricsAutoFollow(until - 1, until))
        assertTrue(lyricsAutoFollow(until, until))
        assertTrue(lyricsAutoFollow(now, 0L))
    }

    @Test
    fun activeLineSitsAboutOneThirdDown() {
        assertEquals(0, lyricAnchorOffset(0))
        assertEquals(-100, lyricAnchorOffset(300))
    }

    @Test
    fun menuShowsFolderWhenTheSongHasOneAndOmitsShareUnlessTheFileIsLocal() {
        assertFalse(PlayerMenuAction.GoToFolder in playerMenuActions(canShare = true))
        val withFolder = playerMenuActions(canShare = true, canGoToFolder = true)
        assertEquals(PlayerMenuAction.GoToArtist, withFolder[withFolder.indexOf(PlayerMenuAction.GoToFolder) - 1])
        assertEquals(PlayerMenuAction.AddToPlaylist, withFolder[withFolder.indexOf(PlayerMenuAction.GoToFolder) + 1])
        assertEquals(
            listOf(
                PlayerMenuAction.SleepTimer,
                PlayerMenuAction.GoToAlbum,
                PlayerMenuAction.GoToArtist,
                PlayerMenuAction.AddToPlaylist,
                PlayerMenuAction.Share,
                PlayerMenuAction.SpeedPitch,
            ),
            playerMenuActions(canShare = true),
        )
        assertFalse(PlayerMenuAction.Share in playerMenuActions(canShare = false))
    }

    @Test
    fun telegramWithoutALocalFileCannotBeShared() {
        assertFalse(canShareLocalFile(SourceKind.Telegram, null, null))
        assertFalse(canShareLocalFile(SourceKind.Telegram, 4L, null))
        assertTrue(canShareLocalFile(SourceKind.MediaStore, 4L, null))
        assertTrue(canShareLocalFile(SourceKind.Saf, null, "content://docs/1"))
        assertTrue(canShareLocalFile(SourceKind.TelegramDownloaded, 4L, null))
        assertFalse(canShareLocalFile(SourceKind.MediaStore, 0L, " "))
    }

    @Test
    fun audioOutputUsesThePlatformPanel() {
        assertEquals("android.settings.SOUND_SETTINGS", audioOutputAction(26))
        assertEquals("android.settings.panel.action.VOLUME", audioOutputAction(29))
        assertEquals("android.settings.panel.action.MEDIA_OUTPUT", audioOutputAction(34))
    }
}
