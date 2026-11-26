// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import java.text.Collator
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ListSortTest {
    private val us = sortingCollator(Locale.US)
    private val fa = sortingCollator(Locale.forLanguageTag("fa"))

    @Test
    fun eachFieldSortsAscendingAndDescending() {
        val low = track(
            id = "low",
            title = "Alpha",
            artist = "Ada",
            album = "Amber",
            dateAddedMs = 10L,
            durationMs = 1_000L,
            fileName = "track2.mp3",
            folder = "Music/A",
            playCount = 1L,
            lastPlayedAtMs = 10L,
        )
        val high = track(
            id = "high",
            title = "Beta",
            artist = "Bea",
            album = "Bronze",
            dateAddedMs = 20L,
            durationMs = 5_000L,
            fileName = "track10.mp3",
            folder = "Music/B",
            playCount = 9L,
            lastPlayedAtMs = 50L,
        )
        val rows = listOf(high, low)
        for (field in ListSortField.entries) {
            val ascending = sortTracks(rows, ListSort(field, descending = false), us).map { it.id }
            val descending = sortTracks(rows, ListSort(field, descending = true), us).map { it.id }
            assertEquals(listOf("low", "high"), ascending, field.name)
            assertEquals(listOf("high", "low"), descending, field.name)
        }
    }

    @Test
    fun playFactsKeepMissingLastAndBreakTiesByTitle() {
        val alpha = track(id = "a", title = "Alpha", playCount = 2L, lastPlayedAtMs = 100L)
        val beta = track(id = "b", title = "Beta", playCount = 2L, lastPlayedAtMs = 50L)
        val zebra = track(id = "z", title = "Zebra", playCount = 9L, lastPlayedAtMs = 100L)
        val missing = track(id = "m", title = "Middle")
        val rows = listOf(zebra, missing, beta, alpha)
        assertEquals(
            listOf("Alpha", "Beta", "Zebra", "Middle"),
            sortTracks(rows, ListSort(ListSortField.PlayCount, false), us).map { it.title },
        )
        assertEquals(
            listOf("Zebra", "Alpha", "Beta", "Middle"),
            sortTracks(rows, ListSort(ListSortField.PlayCount, true), us).map { it.title },
        )
        assertEquals(
            listOf("Beta", "Alpha", "Zebra", "Middle"),
            sortTracks(rows, ListSort(ListSortField.LastPlayed, false), us).map { it.title },
        )
        assertEquals(
            listOf("Alpha", "Zebra", "Beta", "Middle"),
            sortTracks(rows, ListSort(ListSortField.LastPlayed, true), us).map { it.title },
        )
    }

    @Test
    fun fileNamesUseNaturalOrder() {
        val ten = track(id = "ten", title = "Ten", fileName = "track10.mp3", folder = "Music/A")
        val two = track(id = "two", title = "Two", fileName = "track2.mp3", folder = "Music/A")
        assertEquals(
            listOf("two", "ten"),
            sortTracks(listOf(ten, two), ListSort(ListSortField.FileName, false), us).map { it.id },
        )
        assertEquals(
            listOf("ten", "two"),
            sortTracks(listOf(ten, two), ListSort(ListSortField.FileName, true), us).map { it.id },
        )
        assertEquals(
            listOf("two", "ten"),
            sortTracks(listOf(ten, two), ListSort(ListSortField.Folder, false), us).map { it.id },
        )
    }

    @Test
    fun persianCollationFoldsKafAndYehAndFollowsThePlatformCollator() {
        val folded = compareTracks(
            track(id = "fa", title = "کتاب"),
            track(id = "ar", title = "كتاب"),
            ListSort(ListSortField.Title),
            fa,
        )
        assertEquals(0, folded)
        val yeh = compareTracks(
            track(id = "fa", title = "علی"),
            track(id = "ar", title = "علي"),
            ListSort(ListSortField.Title),
            fa,
        )
        assertEquals(0, yeh)
        val platform = Collator.getInstance(Locale.forLanguageTag("fa")).apply {
            strength = Collator.SECONDARY
        }
        val viaSort = compareTracks(
            track(id = "beh", title = "ب"),
            track(id = "peh", title = "پ"),
            ListSort(ListSortField.Title),
            fa,
        )
        assertEquals(
            platform.compare(collationKey("ب"), collationKey("پ")),
            viaSort,
        )
        assertTrue(viaSort < 0)
        val caseTie = compareTracks(
            track(id = "a", title = "Beta"),
            track(id = "b", title = "beta"),
            ListSort(ListSortField.Title),
            us,
        )
        assertEquals(0, caseTie)
    }

    @Test
    fun tokensRoundTripEveryField() {
        for (field in ListSortField.entries) {
            val sort = ListSort(field, descending = field.ordinal % 2 == 0)
            assertEquals(sort, listSortOfToken(sort.token()))
        }
        assertEquals(null, listSortOfToken("nope"))
        assertEquals(ListSortKeys.album("a:b"), "album:a:b")
        assertEquals("smart:recently_played", ListSortKeys.smart("recently_played"))
        assertEquals("playlist:9", ListSortKeys.playlist("9"))
    }

    private fun track(
        id: String,
        title: String = id,
        artist: String = "",
        album: String = "",
        dateAddedMs: Long = 0L,
        durationMs: Long = 0L,
        fileName: String = "",
        folder: String = "",
        playCount: Long? = null,
        lastPlayedAtMs: Long? = null,
    ) = SortableTrack(
        id = id,
        title = title,
        artist = artist,
        album = album,
        dateAddedMs = dateAddedMs,
        durationMs = durationMs,
        fileName = fileName,
        folder = folder,
        playCount = playCount,
        lastPlayedAtMs = lastPlayedAtMs,
    )
}
