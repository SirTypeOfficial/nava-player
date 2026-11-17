// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlaybackMetadataTest {
    @Test
    fun titleIsTheSongNameNotTheMediaId() {
        val id = "ms:external_primary:1000001023"
        val item = ClientItem(
            mediaId = id,
            uri = "content://media/external_primary/audio/media/1000001023",
            title = "Tone A",
            artist = "Ada",
            albumTitle = "Ones",
            albumArtist = "Ada",
            durationMs = 180_000,
            artworkUri = "content://media/external/audio/albumart/3",
        ).toPlaybackItem()
        assertEquals("Tone A", item.mediaMetadata.title.toString())
        assertEquals("Tone A", item.mediaMetadata.displayTitle.toString())
        assertEquals("Ada", item.mediaMetadata.artist.toString())
        assertEquals("Ones", item.mediaMetadata.albumTitle.toString())
        assertEquals("Ada", item.mediaMetadata.albumArtist.toString())
        assertEquals(180_000L, item.mediaMetadata.durationMs)
        assertEquals("content://media/external/audio/albumart/3", item.mediaMetadata.artworkUri.toString())
        assertNotEquals(id, item.mediaMetadata.title.toString())
    }

    @Test
    fun missingTitleFallsBackToTheFileName() {
        val id = "ms:external_primary:1000001023"
        val fromId = playbackTitle(id, "file:///sdcard/Music/local_tone_a.mp3", id)
        val fromBlank = playbackTitle(null, "file:///sdcard/Music/dup_of_tone_a.mp3", id)
        assertEquals("local_tone_a", fromId)
        assertEquals("dup_of_tone_a", fromBlank)
        assertNotEquals(id, fromId)
        assertEquals("", playbackTitle(null, null, id))
    }

    @Test
    fun promoTitleFallsBackToTheFileAndTheArtistIsCleaned() {
        val item = ClientItem(
            mediaId = "ms:external:1",
            uri = "file:///sdcard/Music/Ada - Dawn.mp3",
            title = ":::Myteh-Song.biz::",
            artist = "|@musicstar2|",
            albumTitle = "[BargMusic18.Com - BargMusic.Com]",
        ).toPlaybackItem(unknownArtist = "Unknown artist", unknownAlbum = "Unknown album")
        assertEquals("Dawn", item.mediaMetadata.title.toString())
        assertEquals("Ada", item.mediaMetadata.artist.toString())
        assertEquals("Unknown album", item.mediaMetadata.albumTitle.toString())
    }

    @Test
    fun unknownCreditBecomesTheLocalizedFallback() {
        val item = ClientItem(
            mediaId = "ms:external:1",
            uri = "content://media/external/audio/media/1",
            title = "Tone",
            artist = "<unknown>",
            albumTitle = " ",
        ).toPlaybackItem(unknownArtist = "Unknown artist", unknownAlbum = "Unknown album")
        assertEquals("Unknown artist", item.mediaMetadata.artist.toString())
        assertEquals("Unknown album", item.mediaMetadata.albumTitle.toString())
    }
}
