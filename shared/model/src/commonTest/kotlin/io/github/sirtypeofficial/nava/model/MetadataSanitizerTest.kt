// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Pre-written acceptance test for item m1 (written by the planner, NOT by the coding agent).
 * Agents must not edit this file. Hostile corpus mirrors kit-0.8.3/fixtures/hostile/MANIFEST.tsv.
 */
class MetadataSanitizerTest {
    private val corpus: List<String?> = listOf(
        null, "", " ", "\u0000", "\u0000\u0000\u0000",
        "Nul\u0000Inside Title", "Artist\u0000Two", "\u0000lead", "trail\u0000",
        "Ctl\u0001\u0002\u0007\u001b[31mRed\u007f\u0085End", "Tab\tNew\nLine\rArtist",
        "\u202eevil.mp3\u202c Title", "\u2067Isolate\u2069", "\ufeffBOM Album", "x\uFFFEy\uFFFFz",
        "Lone \uD83D Surrogate", "Low \uDE00 first", "\uD83D", "ok \uD83C\uDFB5 pair",
        "Very long title ".repeat(400), "A".repeat(5000),
        "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67 Family",
        "\u0622\u0647\u0646\u06AF \u0646\u06CC\u0645\u200C\u0641\u0627\u0635\u0644\u0647",
        "<b>Bold</b> &amp; \"q\" %s %n {0} \${x}", "   \u00A0\u2009  ", "line\u2028sep\u2029para",
    )

    @Test
    fun neverThrowsAndNeverLeaksUnsafeCharacters() {
        for (raw in corpus) {
            val out = MetadataSanitizer.text(raw)
            assertFalse(MetadataSanitizer.hasUnsafeChars(out), "unsafe output for ${raw?.take(20)}")
            for (ch in out) {
                val c = ch.code
                assertFalse(c < 0x20 || c == 0x7F || c in 0x80..0x9F, "control U+${c.toString(16)} left")
                assertFalse(c in 0x202A..0x202E || c in 0x2066..0x2069 || c == 0xFEFF || c == 0xFFFE || c == 0xFFFF)
                assertFalse(c == 0x2028 || c == 0x2029)
            }
            assertTrue(out.length <= MetadataSanitizer.MAX_TEXT_CHARS, "too long: ${out.length}")
            assertEquals(out, out.trim(), "not trimmed")
            assertFalse(out.contains("  "), "double space left")
        }
    }

    @Test
    fun isIdempotent() {
        for (raw in corpus) {
            val once = MetadataSanitizer.text(raw)
            assertEquals(once, MetadataSanitizer.text(once))
        }
    }

    @Test
    fun nulSeparatedValuesBecomeACommaList() {
        assertEquals("Nul, Inside Title", MetadataSanitizer.text("Nul\u0000Inside Title"))
        assertEquals("A, B", MetadataSanitizer.text("A\u0000\u0000B"))
        assertEquals("lead", MetadataSanitizer.text("\u0000lead"))
        assertEquals("trail", MetadataSanitizer.text("trail\u0000"))
        assertEquals("", MetadataSanitizer.text("\u0000\u0000"))
    }

    @Test
    fun controlsBecomeSpacesOrVanish() {
        assertEquals("Tab New Line Artist", MetadataSanitizer.text("Tab\tNew\nLine\rArtist"))
        assertEquals("Ctl[31mRed End", MetadataSanitizer.text("Ctl\u0001\u0002\u0007\u001b[31mRed\u007f\u0085End"))
        assertEquals("line sep para", MetadataSanitizer.text("line\u2028sep\u2029para"))
        assertEquals("evil.mp3 Title", MetadataSanitizer.text("\u202eevil.mp3\u202c Title"))
        assertEquals("BOM Album", MetadataSanitizer.text("\ufeffBOM Album"))
        assertEquals("", MetadataSanitizer.text("   \u00A0\u2009  "))
    }

    @Test
    fun brokenSurrogatesBecomeReplacementCharacter() {
        assertEquals("Lone \uFFFD Surrogate", MetadataSanitizer.text("Lone \uD83D Surrogate"))
        assertEquals("Low \uFFFD first", MetadataSanitizer.text("Low \uDE00 first"))
        assertEquals("ok \uD83C\uDFB5 pair", MetadataSanitizer.text("ok \uD83C\uDFB5 pair"))
    }

    @Test
    fun keepsLettersEmojiJoinersAndPersian() {
        val family = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67 Family"
        assertEquals(family, MetadataSanitizer.text(family))
        val persian = "\u0622\u0647\u0646\u06AF \u0646\u06CC\u0645\u200C\u0641\u0627\u0635\u0644\u0647"
        assertEquals(persian, MetadataSanitizer.text(persian))
        val markup = "<b>Bold</b> &amp; \"q\" %s %n {0} \${x}"
        assertEquals(markup, MetadataSanitizer.text(markup))
    }

    @Test
    fun longTextIsCutWithoutSplittingASurrogatePair() {
        val out = MetadataSanitizer.text("A".repeat(5000))
        assertEquals(MetadataSanitizer.MAX_TEXT_CHARS, out.length)
        assertTrue(out.endsWith("\u2026"))
        val emoji = "\uD83C\uDFB5".repeat(400) // 800 UTF-16 units
        val cut = MetadataSanitizer.text(emoji, maxChars = 10)
        assertTrue(cut.length <= 10)
        assertFalse(cut.dropLast(1).last().isHighSurrogate(), "split pair: $cut")
        assertEquals("abc", MetadataSanitizer.text("abc", maxChars = 3))
    }

    @Test
    fun unknownBucketIsPassedThroughUntouched() {
        assertEquals(UNKNOWN_CREDIT_BUCKET, MetadataSanitizer.text(UNKNOWN_CREDIT_BUCKET))
        assertFalse(MetadataSanitizer.hasUnsafeChars(UNKNOWN_CREDIT_BUCKET))
    }

    @Test
    fun hasUnsafeCharsFlagsOnlyRealProblems() {
        assertTrue(MetadataSanitizer.hasUnsafeChars("a\u0000b"))
        assertTrue(MetadataSanitizer.hasUnsafeChars("\u202eabc"))
        assertTrue(MetadataSanitizer.hasUnsafeChars("x\uD83Dy"))
        assertFalse(MetadataSanitizer.hasUnsafeChars("Normal \uD83C\uDFB5 \u0622\u0647\u0646\u06AF"))
        assertFalse(MetadataSanitizer.hasUnsafeChars(null))
        assertFalse(MetadataSanitizer.hasUnsafeChars(""))
    }

    @Test
    fun numbersAreParsedDefensively() {
        assertEquals(2020, MetadataSanitizer.year("2020"))
        assertEquals(2020, MetadataSanitizer.year(" 2020-05-01 "))
        assertNull(MetadataSanitizer.year("abcd"))
        assertNull(MetadataSanitizer.year("0000"))
        assertNull(MetadataSanitizer.year("99999999999999999999"))
        assertNull(MetadataSanitizer.year(null))
        assertEquals(3, MetadataSanitizer.trackNumber("3/12"))
        assertEquals(7, MetadataSanitizer.trackNumber(" 07 "))
        assertNull(MetadataSanitizer.trackNumber("-5/0"))
        assertNull(MetadataSanitizer.trackNumber("NaN"))
        assertNull(MetadataSanitizer.trackNumber("0"))
        assertNull(MetadataSanitizer.trackNumber("999999999999"))
        assertEquals(0L, MetadataSanitizer.durationMs(null))
        assertEquals(0L, MetadataSanitizer.durationMs(-1L))
        assertEquals(0L, MetadataSanitizer.durationMs(49L * 60 * 60 * 1000))
        assertEquals(180_000L, MetadataSanitizer.durationMs(180_000L))
    }
}
