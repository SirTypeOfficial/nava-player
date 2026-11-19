// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Pre-written acceptance test for item m2. Agents must not edit this file. */
class DisplayMetadataHostileTest {
    private val hostile = listOf(
        "Nul\u0000Inside Title", "Artist\u0000Two", "Ctl\u0001\u0007\u001b[31mRed\u007f", "Tab\tNew\nLine",
        "\u202eevil.mp3\u202c Title", "\ufeffBOM Album", "Lone \uD83D Surrogate", "A".repeat(5000),
        "@channel_bot https://t.me/x Song [www.site.ir]", "|@musicstar2|", "<unknown>", "",
    )

    @Test
    fun cleanNeverLeaksControlCharacters() {
        for (raw in hostile) {
            val out = DisplayMetadataNormalizer.clean(raw)
            assertFalse(MetadataSanitizer.hasUnsafeChars(out), "clean leaked for ${raw.take(20)}")
            assertFalse(out.length > MetadataSanitizer.MAX_TEXT_CHARS)
            val key = DisplayMetadataNormalizer.searchKey(raw)
            assertFalse(key.contains('\u0000'), "searchKey leaked NUL")
        }
    }

    @Test
    fun nulSeparatedCreditsSplitIntoArtists() {
        assertEquals("Nul, Inside Title", DisplayMetadataNormalizer.clean("Nul\u0000Inside Title"))
        assertEquals(listOf("First", "Second"), DisplayMetadataNormalizer.artistParts("First\u0000Second"))
    }

    @Test
    fun presentCleansEveryField() {
        val shown = DisplayMetadataNormalizer.present("\u202eTitle\u202c", "A\u0000B", "\ufeffAlb", "x.mp3")
        assertEquals("Title", shown.title)
        assertEquals("A, B", shown.artist)
        assertEquals("Alb", shown.album)
    }

    @Test
    fun unknownBucketKeepsItsMeaning() {
        assertEquals(UNKNOWN_CREDIT_BUCKET, DisplayMetadataNormalizer.clean(UNKNOWN_CREDIT_BUCKET))
        assertEquals(UNKNOWN_CREDIT_BUCKET, DisplayMetadataNormalizer.present("T", UNKNOWN_CREDIT_BUCKET, null, null).artist)
    }
}
