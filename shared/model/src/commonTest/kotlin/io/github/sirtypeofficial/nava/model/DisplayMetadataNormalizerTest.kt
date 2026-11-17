// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

import kotlin.test.Test
import kotlin.test.assertEquals

class DisplayMetadataNormalizerTest {
    @Test
    fun promoExamplesBecomeEmpty() {
        assertEquals("", DisplayMetadataNormalizer.clean(":::Myteh-Song.biz::"))
        assertEquals("", DisplayMetadataNormalizer.clean("[BargMusic18.Com - BargMusic.Com]"))
        assertEquals("", DisplayMetadataNormalizer.clean("@AHNGE_SISTEMI تلگرام"))
        assertEquals("", DisplayMetadataNormalizer.clean("|@musicstar2|"))
    }

    @Test
    fun severalPromoTokensLeaveTheSong() {
        assertEquals(
            "Night Drive",
            DisplayMetadataNormalizer.clean(
                "Night Drive |@musicstar2| :::Myteh-Song.biz:: [BargMusic18.Com - BargMusic.Com] @AHNGE_SISTEMI تلگرام",
            ),
        )
    }

    @Test
    fun persianTextAndZwnjStay() {
        assertEquals("شب یلدا", DisplayMetadataNormalizer.clean("  شب\u00A0یلدا  "))
        assertEquals("می\u200Cخواهم", DisplayMetadataNormalizer.clean("می\u200Cخواهم"))
        assertEquals("Night (Live)", DisplayMetadataNormalizer.clean("Night (Live)"))
        assertEquals("Rock - Live", DisplayMetadataNormalizer.clean("Rock - Live"))
    }

    @Test
    fun arabicLettersUsePersianForms() {
        assertEquals("کتاب شعر", DisplayMetadataNormalizer.clean("\u0643\u062A\u0627\u0628 \u0634\u0639\u0631"))
        assertEquals("موزیک", DisplayMetadataNormalizer.clean("\u0645\u0648\u0632\u064A\u06A9"))
        assertEquals("هدی", DisplayMetadataNormalizer.clean("\u0647\u062F\u0649"))
        assertEquals(
            DisplayMetadataNormalizer.clean("کتاب"),
            DisplayMetadataNormalizer.clean("كتاب"),
        )
    }

    @Test
    fun emptyOrGarbageTagFallsBackToArtistDashTitle() {
        val shown = DisplayMetadataNormalizer.present(
            title = ":::Myteh-Song.biz::",
            artist = "@AHNGE_SISTEMI تلگرام",
            album = "[BargMusic18.Com - BargMusic.Com]",
            fileName = "/Music/Artist - Title.mp3",
        )
        assertEquals("Title", shown.title)
        assertEquals("Artist", shown.artist)
        assertEquals("", shown.album)
        assertEquals(
            "Dawn",
            DisplayMetadataNormalizer.present(null, "|@musicstar2|", null, "Sara_-_Dawn.mp3").title,
        )
        assertEquals("Sara", DisplayMetadataNormalizer.present(null, "|@musicstar2|", null, "Sara_-_Dawn.mp3").artist)
    }

    @Test
    fun realCreditsWinOverTheFileName() {
        val shown = DisplayMetadataNormalizer.present(
            title = "Night",
            artist = "Ada",
            album = "Hits",
            fileName = "Other - Other.mp3",
        )
        assertEquals("Night", shown.title)
        assertEquals("Ada", shown.artist)
        assertEquals("Hits", shown.album)
    }

    @Test
    fun unknownBucketIsKept() {
        assertEquals(
            UNKNOWN_CREDIT_BUCKET,
            DisplayMetadataNormalizer.present("Song", UNKNOWN_CREDIT_BUCKET, null, "Ada - Night.mp3").artist,
        )
    }

    @Test
    fun multiArtistSeparatorsStayAndSplit() {
        assertEquals(listOf("Ada", "Bob"), DisplayMetadataNormalizer.artistParts("Ada & Bob |@musicstar2|"))
        assertEquals(listOf("Ada", "Bob"), DisplayMetadataNormalizer.artistParts("Ada, Bob"))
        assertEquals(listOf("آدا", "بابک"), DisplayMetadataNormalizer.artistParts("آدا، بابک"))
        assertEquals(listOf("Ada", "Bob"), DisplayMetadataNormalizer.artistParts("Ada feat. Bob"))
        assertEquals(listOf("Ada", "Bob"), DisplayMetadataNormalizer.artistParts("Ada ft. Bob"))
        assertEquals("Ada feat. Bob", DisplayMetadataNormalizer.clean("Ada feat. |@musicstar2| Bob"))
    }

    @Test
    fun searchKeyDropsThePromoAndKeepsTheSong() {
        assertEquals("night drive", DisplayMetadataNormalizer.searchKey("Night Drive [BargMusic18.Com]"))
        assertEquals("", DisplayMetadataNormalizer.searchKey(":::Myteh-Song.biz::"))
        assertEquals(TextFold.fold("کتاب"), DisplayMetadataNormalizer.searchKey("كتاب"))
    }

    @Test
    fun cleanIsIdempotent() {
        val samples = listOf(
            "Night (Live)",
            "می\u200Cخواهم",
            "Ada feat. Bob",
            ":::Myteh-Song.biz::",
            "|@musicstar2|",
        )
        samples.forEach { sample ->
            val once = DisplayMetadataNormalizer.clean(sample)
            assertEquals(once, DisplayMetadataNormalizer.clean(once))
        }
    }
}
