// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class LrcLibParseTest {
    @Test
    fun userAgentAndDurationRounding() {
        assertEquals(
            "Nava/0.7.0 (https://github.com/SirTypeOfficial/nava-player)",
            lrcLibUserAgent("0.7.0"),
        )
        assertEquals(8_000, LRCLIB_TIMEOUT_MS)
        assertEquals(180, lyricsDurationSeconds(180_400))
        assertEquals(181, lyricsDurationSeconds(180_500))
        assertEquals(0, lyricsDurationSeconds(0))
    }

    @Test
    fun queryEncodesTitleArtistAlbumAndDuration() {
        val query = LrcLibQuery(title = "A B&c", artist = "ن", album = "Live", durationSec = 180)
        assertEquals(
            "/api/get?track_name=A%20B%26c&artist_name=%D9%86&album_name=Live&duration=180",
            query.getPath(),
        )
        assertEquals(
            "/api/search?track_name=A%20B%26c&artist_name=%D9%86",
            query.searchPath(),
        )
    }

    @Test
    fun syncedPlainInstrumentalAndEmpty() {
        val synced = outcomeFromBody(
            """{"instrumental":false,"plainLyrics":"plain","syncedLyrics":"[00:01.00]Hello\n[00:02.00]There"}""",
        )
        val text = assertIs<LrcLibOutcome.Text>(synced)
        val parsed = parseLrc(text.raw)
        assertEquals(listOf("Hello", "There"), parsed?.lines?.map { it.text })
        assertEquals(true, parsed?.synced)

        val plain = outcomeFromBody("""{"instrumental":false,"syncedLyrics":null,"plainLyrics":"Only plain"}""")
        assertEquals("Only plain", assertIs<LrcLibOutcome.Text>(plain).raw)

        val instrumental = outcomeFromBody(
            """{"instrumental":true,"syncedLyrics":"[00:01.00]Ignored","plainLyrics":"Ignored"}""",
        )
        assertEquals(LrcLibOutcome.Instrumental, instrumental)

        assertEquals(
            LrcLibOutcome.NotFound,
            outcomeFromBody("""{"instrumental":false,"syncedLyrics":null,"plainLyrics":""}"""),
        )
        assertEquals(LrcLibOutcome.Unavailable, outcomeFromBody("not-json"))
    }

    @Test
    fun searchPicksTheClosestDurationInsideThreeSeconds() {
        val body = """
            [
              {"duration":200,"instrumental":false,"syncedLyrics":"[00:01.00]Far"},
              {"duration":183,"instrumental":false,"syncedLyrics":"[00:01.00]Near"},
              {"duration":184,"instrumental":false,"syncedLyrics":"[00:01.00]Tie"}
            ]
        """.trimIndent()
        val hit = assertIs<LrcLibOutcome.Text>(pickSearch(body, 180))
        assertEquals("[00:01.00]Near", hit.raw)
        assertEquals(LrcLibOutcome.NotFound, pickSearch(body, 190))
        assertEquals(LrcLibOutcome.NotFound, pickSearch("[]", 180))
    }

    @Test
    fun get404SearchesOnceAndOtherFailuresDoNot() {
        val query = LrcLibQuery("Dawn", "Artist", "Album", 180)
        val paths = mutableListOf<String>()
        val found = LrcLibGateway { path ->
            paths += path
            if (path.startsWith("/api/get")) {
                LrcLibHttpResult(404, "")
            } else {
                LrcLibHttpResult(200, """[{"duration":181,"instrumental":false,"plainLyrics":"From search"}]""")
            }
        }.lookup(query)
        assertEquals(listOf(query.getPath(), query.searchPath()), paths)
        assertEquals("From search", assertIs<LrcLibOutcome.Text>(found).raw)

        var calls = 0
        val missing = LrcLibGateway {
            calls += 1
            LrcLibHttpResult(404, "")
        }.lookup(query)
        assertEquals(LrcLibOutcome.NotFound, missing)
        assertEquals(2, calls)

        calls = 0
        val down = LrcLibGateway {
            calls += 1
            LrcLibHttpResult(500, "")
        }.lookup(query)
        assertEquals(LrcLibOutcome.Unavailable, down)
        assertEquals(1, calls)

        val thrown = LrcLibGateway { throw IllegalStateException("offline") }.lookup(query)
        assertEquals(LrcLibOutcome.Unavailable, thrown)

        val direct = LrcLibGateway {
            LrcLibHttpResult(200, """{"instrumental":false,"syncedLyrics":"[00:01.00]Direct"}""")
        }.lookup(query)
        assertEquals("[00:01.00]Direct", assertIs<LrcLibOutcome.Text>(direct).raw)
        assertTrue(direct is LrcLibOutcome.Text)
    }
}
