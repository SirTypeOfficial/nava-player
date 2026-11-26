// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.model.TextFold
import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ArtistNameParserTest {
    @Test
    fun stripsIndexesAndSitesAndSplitsCollaborations() {
        val cases = listOf(
            "01.Sepehr Khalse" to listOf("Sepehr Khalse"),
            "01. Sepehr Khalse" to listOf("Sepehr Khalse"),
            "01 - Sepehr Khalse" to listOf("Sepehr Khalse"),
            "1) Sepehr Khalse" to listOf("Sepehr Khalse"),
            "1)Sepehr Khalse" to listOf("Sepehr Khalse"),
            "۰۱.سپهر خالصه" to listOf("سپهر خالصه"),
            "01.Sepehr Khalse - نیک موزیک" to listOf("Sepehr Khalse"),
            "سپهر - نیک\u200Cموزیک" to listOf("سپهر"),
            "Sepehr Khalse - nikmusic" to listOf("Sepehr Khalse"),
            "Artist (www.x.com)" to listOf("Artist"),
            "Artist @musicstar2" to listOf("Artist"),
            "Rock - Live" to listOf("Rock - Live"),
            "AC/DC" to listOf("AC/DC"),
            "AC / DC" to listOf("AC / DC"),
            "01. AC/DC" to listOf("AC/DC"),
            "Simon & Garfunkel" to listOf("Simon & Garfunkel"),
            "Simon and Garfunkel" to listOf("Simon and Garfunkel"),
            "Simon & Garfunkel feat. Bob" to listOf("Simon & Garfunkel", "Bob"),
            "Ada & Bob" to listOf("Ada", "Bob"),
            "Ada feat. Bob" to listOf("Ada", "Bob"),
            "Ada ft. Bob" to listOf("Ada", "Bob"),
            "Ada ft Bob" to listOf("Ada", "Bob"),
            "Ada feat.Bob" to listOf("Ada", "Bob"),
            "Ada featuring Bob" to listOf("Ada", "Bob"),
            "Ada x Bob" to listOf("Ada", "Bob"),
            "Ada, Bob" to listOf("Ada", "Bob"),
            "Ada feat. Bob & Cara" to listOf("Ada", "Bob", "Cara"),
            "آدا، بابک" to listOf("آدا", "بابک"),
            "آدا،بابک" to listOf("آدا", "بابک"),
            "آدا و بابک" to listOf("آدا", "بابک"),
            "جواد" to listOf("جواد"),
            "Fox" to listOf("Fox"),
            "Relax" to listOf("Relax"),
            "2Pac" to listOf("2Pac"),
            "10cc" to listOf("10cc"),
            "21 Savage" to listOf("21 Savage"),
            "Jay-Z" to listOf("Jay-Z"),
            "A-ha" to listOf("A-ha"),
            "R & B" to listOf("R & B"),
            "Ada and Bob" to listOf("Ada and Bob"),
            "Ada xBob" to listOf("Ada xBob"),
        )
        cases.forEach { (raw, expected) ->
            val parsed = ArtistNameParser.parse(raw).map { it.name }
            assertEquals(expected, parsed, raw)
            if (expected.size == 1) {
                assertEquals(expected, ArtistNameParser.parse(expected[0]).map { it.name }, raw)
            }
        }
    }

    @Test
    fun siteOnlyCreditsAndPlaceholdersAreEmpty() {
        assertEquals(emptyList(), ArtistNameParser.parse(null))
        assertEquals(emptyList(), ArtistNameParser.parse("   "))
        assertEquals(emptyList(), ArtistNameParser.parse("<unknown>"))
        assertEquals(emptyList(), ArtistNameParser.parse(UNKNOWN_CREDIT_BUCKET))
        assertEquals(emptyList(), ArtistNameParser.parse("نیک موزیک"))
        assertEquals(emptyList(), ArtistNameParser.parse("@musicstar2"))
        assertEquals(emptyList(), ArtistNameParser.parse("(www.x.com)"))
        assertEquals(emptyList(), ArtistNameParser.parse("آهنگ جدید"))
        assertEquals(
            listOf(UNKNOWN_CREDIT_BUCKET),
            ArtistNameParser.interpret(UNKNOWN_CREDIT_BUCKET).map { it.name },
        )
    }

    @Test
    fun caseWhitespaceAndZwnjShareOneId() {
        assertEquals(
            ArtistNameParser.groupKey("Sepehr Khalse"),
            ArtistNameParser.groupKey("sepehr   khalse"),
        )
        assertEquals(
            ArtistNameParser.groupKey("می\u200Cخواهم"),
            ArtistNameParser.groupKey("میخواهم"),
        )
        assertEquals(ArtistNameParser.groupKey("AC/DC"), ArtistNameParser.groupKey("AC / DC"))
        assertEquals(
            ArtistNameParser.groupKey("Simon & Garfunkel"),
            ArtistNameParser.groupKey("Simon and Garfunkel"),
        )
        assertEquals(ArtistNameParser.groupKey("علی"), ArtistNameParser.groupKey("علي"))
        assertEquals(
            ArtistNameParser.groupKey("کتاب"),
            TextFold.fold("کتاب"),
        )
    }

    @Test
    fun hostileCreditsDoNotThrow() {
        val samples = listOf(
            "\u0000",
            "\u202E".repeat(40),
            "A".repeat(10_000),
            "01.\u0000Sepehr \u200C - نیک موزیک",
            "Ada & Bob\u202Efeat. Cara",
        )
        samples.forEach { sample ->
            val parsed = ArtistNameParser.parse(sample)
            assertTrue(parsed.all { it.name.isNotEmpty() && it.groupKey.isNotEmpty() })
        }
    }
}
