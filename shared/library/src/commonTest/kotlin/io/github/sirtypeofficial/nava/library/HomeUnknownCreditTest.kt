// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Pre-written acceptance test for item m3. Agents must not edit this file.
 * Regression for the 0.8.2 smoke: songs without an artist tag reached Home cards as the raw
 * "\u0000unknown" bucket key, and the NUL crashed `uiautomator dump` (and showed a broken label).
 */
class HomeUnknownCreditTest {
    @Test
    fun noHomeItemCarriesTheRawUnknownBucket() {
        val tracks = (1..12).map { index ->
            HomeTrack(
                copyId = "t$index",
                clusterKey = "t$index",
                title = "Song $index",
                artistName = if (index % 2 == 0) UNKNOWN_CREDIT_BUCKET else "Ada",
                artistId = null,
                albumId = if (index % 3 == 0) "alb-$index" else null,
                albumTitle = if (index % 3 == 0) UNKNOWN_CREDIT_BUCKET else null,
                genre = null,
                addedAtMs = 900L + index,
                playCount = if (index <= 6) index else 0,
                lastPlayedAtMs = if (index <= 6) 950L + index else null,
                favoritedAtMs = null,
                mediaStoreAlbumId = null,
                telegram = false,
            )
        }
        val albums = listOf(HomeAlbum("alb-3", "Real Album", UNKNOWN_CREDIT_BUCKET, null))
        val model = buildHome(HomeInput(tracks, albums, emptyList(), emptyList(), 1_000L), 10)
        val items = model.shelves.flatMap { it.items }
        assertTrue(items.any { it is HomeItem.Track }, "fixture must produce at least one track card")
        for (item in items) {
            assertFalse(item.toString().contains('\u0000'), "raw bucket leaked into $item")
        }
    }
}
