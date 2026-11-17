// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import io.github.sirtypeofficial.nava.model.SourceKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class LyricsLookupTest {
    @Test
    fun sidecarThenEmbeddedThenOnline() = runTest {
        var online = 0
        val onlineText = suspend { _: LrcLibQuery ->
            online += 1
            LrcLibOutcome.Text("[00:01.00]Online")
        }
        val sidecar = loadTrackLyrics(
            request = request(),
            mode = LyricsSource.OfflineAndOnline,
            offline = reader("[00:01.00]Sidecar"),
            online = onlineText,
            store = null,
            nowMs = 0L,
        )
        assertEquals("Sidecar", assertIs<LyricsLoad.Found>(sidecar).lyrics.lines.single().text)
        assertEquals(false, assertIs<LyricsLoad.Found>(sidecar).lyrics.fromLrcLib)
        assertEquals(0, online)

        val embedded = loadTrackLyrics(
            request = request(),
            mode = LyricsSource.OfflineAndOnline,
            offline = reader("[00:01.00]Embedded"),
            online = onlineText,
            store = null,
            nowMs = 0L,
        )
        assertEquals("Embedded", assertIs<LyricsLoad.Found>(embedded).lyrics.lines.single().text)
        assertEquals(0, online)

        val fetched = loadTrackLyrics(
            request = request(),
            mode = LyricsSource.OfflineAndOnline,
            offline = reader(null),
            online = onlineText,
            store = null,
            nowMs = 0L,
        )
        val lyrics = assertIs<LyricsLoad.Found>(fetched).lyrics
        assertEquals("Online", lyrics.lines.single().text)
        assertEquals(true, lyrics.fromLrcLib)
        assertEquals(1, online)
    }

    @Test
    fun offlineOnlyNeverCallsTheProvider() = runTest {
        var calls = 0
        val loaded = loadTrackLyrics(
            request = request(source = SourceKind.Telegram),
            mode = LyricsSource.OfflineOnly,
            offline = reader("[00:01.00]File"),
            online = {
                calls += 1
                LrcLibOutcome.Text("[00:01.00]Online")
            },
            store = MemoryStore(),
            nowMs = 0L,
        )
        assertEquals(LyricsLoad.None, loaded)
        assertEquals(0, calls)
    }

    @Test
    fun cacheHitAndMissTtl() = runTest {
        val store = MemoryStore()
        val query = LrcLibQuery("Dawn", "Artist", "Album", 180)
        val key = lyricsCacheKey(query)
        store.write(key, StoredLyrics(StoredLyricsKind.Text, 0L, "[00:01.00]Cached"))
        var calls = 0
        val hit = loadTrackLyrics(
            request = request(),
            mode = LyricsSource.OfflineAndOnline,
            offline = reader(null),
            online = {
                calls += 1
                LrcLibOutcome.Text("[00:01.00]Fresh")
            },
            store = store,
            nowMs = 5_000L,
        )
        assertEquals("Cached", assertIs<LyricsLoad.Found>(hit).lyrics.lines.single().text)
        assertEquals(true, assertIs<LyricsLoad.Found>(hit).lyrics.fromLrcLib)
        assertEquals(0, calls)

        store.write(key, StoredLyrics(StoredLyricsKind.Miss, 5_000L))
        val freshMiss = loadTrackLyrics(
            request = request(),
            mode = LyricsSource.OfflineAndOnline,
            offline = reader(null),
            online = {
                calls += 1
                LrcLibOutcome.Text("[00:01.00]Fresh")
            },
            store = store,
            nowMs = 5_000L + LYRICS_MISS_TTL_MS - 1L,
        )
        assertEquals(LyricsLoad.None, freshMiss)
        assertEquals(0, calls)

        val expired = loadTrackLyrics(
            request = request(),
            mode = LyricsSource.OfflineAndOnline,
            offline = reader(null),
            online = {
                calls += 1
                LrcLibOutcome.Text("[00:01.00]Fresh")
            },
            store = store,
            nowMs = 5_000L + LYRICS_MISS_TTL_MS,
        )
        assertEquals("Fresh", assertIs<LyricsLoad.Found>(expired).lyrics.lines.single().text)
        assertEquals(1, calls)
        assertEquals(StoredLyricsKind.Text, store.read(key)?.kind)
    }

    @Test
    fun notFoundIsStoredAndANetworkFailureIsNot() = runTest {
        val store = MemoryStore()
        val missing = loadTrackLyrics(
            request = request(),
            mode = LyricsSource.OfflineAndOnline,
            offline = reader(null),
            online = { LrcLibOutcome.NotFound },
            store = store,
            nowMs = 10L,
        )
        assertEquals(LyricsLoad.None, missing)
        assertEquals(StoredLyricsKind.Miss, store.values.values.single().kind)

        store.values.clear()
        val failed = loadTrackLyrics(
            request = request(),
            mode = LyricsSource.OfflineAndOnline,
            offline = reader(null),
            online = { LrcLibOutcome.Unavailable },
            store = store,
            nowMs = 10L,
        )
        assertEquals(LyricsLoad.Unavailable, failed)
        assertEquals(0, store.values.size)

        val instrumental = loadTrackLyrics(
            request = request(),
            mode = LyricsSource.OfflineAndOnline,
            offline = reader(null),
            online = { LrcLibOutcome.Instrumental },
            store = store,
            nowMs = 10L,
        )
        val lyrics = assertIs<LyricsLoad.Found>(instrumental).lyrics
        assertEquals(true, lyrics.instrumental)
        assertEquals(true, lyrics.fromLrcLib)
        assertEquals(StoredLyricsKind.Instrumental, store.values.values.single().kind)
    }

    @Test
    fun storedTextRoundTripsNewlines() {
        val stored = StoredLyrics(StoredLyricsKind.Text, 9L, "[00:01.00]A\\B\nC")
        val decoded = decodeStoredLyrics(encodeStoredLyrics(stored))
        assertEquals(stored, decoded)
        assertEquals(null, decodeStoredLyrics("nope"))
    }

    private fun request(source: SourceKind = SourceKind.MediaStore) = LyricsRequest(
        source = source,
        copyId = "ms:external:1",
        path = "/Music/Dawn.mp3",
        title = "Dawn",
        artist = "Artist",
        album = "Album",
        durationMs = 180_000,
    )

    private fun reader(text: String?) = TrackLyricsReader { _, _, _ -> text }

    private class MemoryStore : LyricsResultStore {
        val values = mutableMapOf<String, StoredLyrics>()
        override fun read(key: String): StoredLyrics? = values[key]
        override fun write(key: String, value: StoredLyrics) {
            values[key] = value
        }
    }
}
