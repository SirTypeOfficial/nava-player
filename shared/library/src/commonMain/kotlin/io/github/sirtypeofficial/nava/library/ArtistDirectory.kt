// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.ArtistRow
import io.github.sirtypeofficial.nava.database.CopyArtistLink
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.ArtistId

/**
 * Groups stored artist rows by [ArtistNameParser] without a schema change.
 * One stored credit can contribute to several artists (`Ada & Bob`), and several stored
 * rows can contribute to one artist (`01. Ada` and `Ada`). Track counts are the copies
 * linked to those rows, counted once.
 */
internal object ArtistDirectory {
    fun assemble(
        rows: List<ArtistRow>,
        links: List<CopyArtistLink>,
        albumOfCopy: Map<String, String?>,
        dropUnlinked: Boolean,
    ): List<Artist> {
        val interpreted = rows.associate { row -> row.id to ArtistNameParser.interpret(row.name) }
        val buckets = LinkedHashMap<String, Bucket>()
        fun bucket(artist: ParsedArtist): Bucket =
            buckets.getOrPut(artist.groupKey) { Bucket() }

        for (row in rows) {
            for (artist in interpreted[row.id].orEmpty()) {
                bucket(artist).names.putIfAbsent(artist.name, 0)
            }
        }
        for (link in links) {
            for (artist in interpreted[link.artistId].orEmpty()) {
                val held = bucket(artist)
                if (held.copies.add(link.copyId)) {
                    held.names[artist.name] = (held.names[artist.name] ?: 0) + 1
                    albumOfCopy[link.copyId]?.let { albumId -> held.albums.add(albumId) }
                }
            }
        }
        return buckets.mapNotNull { (key, held) ->
            if (dropUnlinked && held.copies.isEmpty()) return@mapNotNull null
            val name = chooseName(held.names) ?: return@mapNotNull null
            Artist(
                id = ArtistId(ArtistNameParser.libraryId(key)),
                name = name,
                albumCount = held.albums.size,
                trackCount = held.copies.size,
            )
        }.sortedBy { it.id.value }
    }

    fun storedIdsFor(rows: List<ArtistRow>, groupedId: String): List<String> =
        rows.filter { row ->
            ArtistNameParser.interpret(row.name).any { it.libraryId == groupedId }
        }.map { it.id }

    private fun chooseName(names: Map<String, Int>): String? {
        if (names.isEmpty()) return null
        return names.entries.maxWith(
            compareBy<Map.Entry<String, Int>> { it.value }
                .thenBy { ArtistNameParser.displayRank(it.key) }
                .thenBy { it.key.length },
        ).key
    }

    private class Bucket {
        val names: MutableMap<String, Int> = linkedMapOf()
        val copies: MutableSet<String> = linkedSetOf()
        val albums: MutableSet<String> = linkedSetOf()
    }
}
