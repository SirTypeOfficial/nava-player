// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import io.github.sirtypeofficial.nava.model.TextFold
import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CreditGroupsTest {
    @Test
    fun splitsCollaborationsAndPersianLettersShareAGroupKey() {
        val feat = splitArtistCredit("  Ada   feat.   Bob  ")
        assertEquals("Ada", feat.primary)
        assertEquals(listOf("Bob"), feat.featured)
        assertEquals(listOf("Bob"), splitArtistCredit("Ada ft Bob").featured)
        assertEquals(listOf("Bob"), splitArtistCredit("Ada featuring Bob").featured)
        assertEquals(listOf("Bob"), splitArtistCredit("Ada & Bob").featured)
        assertEquals(listOf("Bob"), splitArtistCredit("Ada x Bob").featured)
        assertEquals(listOf("Bob"), splitArtistCredit("Ada / Bob").featured)
        val persian = splitArtistCredit("آدا، بابک")
        assertEquals("آدا", persian.primary)
        assertEquals(listOf("بابک"), persian.featured)
        assertEquals(listOf("بابک"), splitArtistCredit("آدا،بابک").featured)
        assertEquals(TextFold.fold("علی"), splitArtistCredit("علي").groupKey)
        assertEquals(TextFold.fold("کتاب"), splitArtistCredit("كتاب").groupKey)
        assertEquals(UNKNOWN_GROUP_KEY, splitArtistCredit("<unknown>").groupKey)
        assertEquals(UNKNOWN_GROUP_KEY, splitArtistCredit("   ").groupKey)
        assertEquals("Ada", mostCommonCasing(listOf("ada", "Ada", "Ada")))
    }

    @Test
    fun albumSuffixIsRemovedOnlyWhenItIsATelegramMarker() {
        assertEquals("Hits", normalizeAlbumName("Hits (Telegram)"))
        assertEquals("Hits", normalizeAlbumName("Hits [Telegram]"))
        assertEquals("Live", normalizeAlbumName("Live - Telegram"))
        assertEquals("Telegram of the night", normalizeAlbumName("Telegram of the night"))
        assertNull(normalizeAlbumName("<unknown>"))
    }

    @Test
    fun missingTagsUseTheFileNameAndTheUnknownBucket() {
        val untagged = organiseExternalTrack("123456_night_drive.mp3", EmbeddedTags())
        assertEquals("night drive", untagged.title)
        assertEquals(UNKNOWN_CREDIT_BUCKET, untagged.artistDisplay)
        assertEquals(UNKNOWN_CREDIT_BUCKET, untagged.album)
        assertTrue(untagged.unknown)
        assertEquals(UNKNOWN_GROUP_KEY, untagged.artistGroupKey)
        val tagged = organiseExternalTrack(
            "123_ugly_name.mp3",
            EmbeddedTags(title = "Real", artist = "Ada feat. Bob", album = "Hits (Telegram)"),
        )
        assertEquals("Real", tagged.title)
        assertEquals("Ada", tagged.primaryArtist)
        assertEquals(listOf("Bob"), tagged.featuredArtists)
        assertEquals("Hits", tagged.album)
        val mixed = harmoniseArtistCasing(
            listOf(
                organiseExternalTrack("a.mp3", EmbeddedTags(title = "A", artist = "ada")),
                organiseExternalTrack("b.mp3", EmbeddedTags(title = "B", artist = "Ada")),
                organiseExternalTrack("c.mp3", EmbeddedTags(title = "C", artist = "Ada")),
            ),
        )
        assertEquals(listOf("Ada", "Ada", "Ada"), mixed.map { it.primaryArtist })
    }
}
