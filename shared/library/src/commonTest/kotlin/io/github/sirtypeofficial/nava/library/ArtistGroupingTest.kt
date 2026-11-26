// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.ArtistId
import io.github.sirtypeofficial.nava.model.AudioCodec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class ArtistGroupingTest {
    @Test
    fun mediaStoreCreditsGroupAtReadAndSplitCollaborations() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            repository.replaceMediaStoreScan(
                listOf(
                    draft(1, "One", "01.Sepehr Khalse - نیک موزیک"),
                    draft(2, "Two", "sepehr khalse"),
                    draft(3, "Three", "Ada & Bob"),
                    draft(4, "Four", "Simon & Garfunkel"),
                    draft(5, "Five", "AC/DC"),
                    draft(6, "Six", "آدا و بابک"),
                ),
                "gen",
                10,
            )
            val artists = repository.observeArtists().first()
            val sepehr = artists.single { it.name == "Sepehr Khalse" }
            assertEquals(2, sepehr.trackCount)
            assertEquals(1, artists.count { it.name == "Simon & Garfunkel" })
            assertEquals(1, artists.count { it.name == "AC/DC" })
            assertEquals(setOf("Ada", "Bob"), artists.map { it.name }.filter { it == "Ada" || it == "Bob" }.toSet())
            assertEquals(setOf("آدا", "بابک"), artists.map { it.name }.filter { it == "آدا" || it == "بابک" }.toSet())

            val songs = repository.songs(LibraryQuery(), null, 20).items.associateBy { it.copy.title }
            assertEquals(listOf("Sepehr Khalse"), songs.getValue("One").copy.artists)
            assertEquals(sepehr.id.value, songs.getValue("One").artistLibraryId)
            assertEquals(listOf("Ada", "Bob"), songs.getValue("Three").copy.artists)
            assertEquals(listOf("Simon & Garfunkel"), songs.getValue("Four").copy.artists)
            assertEquals(listOf("AC/DC"), songs.getValue("Five").copy.artists)
            assertEquals(listOf("آدا", "بابک"), songs.getValue("Six").copy.artists)

            val details = repository.artist(sepehr.id)
            assertEquals(setOf("One", "Two"), details?.tracks?.map { it.copy.title }?.toSet())
            val stored = db.libraryDao().observeArtistRows().first().first { it.name.contains("01.") }
            val viaStoredId = repository.artist(ArtistId(stored.id))
            assertEquals(sepehr.id, viaStoredId?.artist?.id)
            assertEquals(setOf("One", "Two"), viaStoredId?.tracks?.map { it.copy.title }?.toSet())

            val ada = repository.artist(ArtistId(ArtistNameParser.libraryId(ArtistNameParser.groupKey("Ada"))))
            assertEquals(listOf("Three"), ada?.tracks?.map { it.copy.title })
            val bob = repository.artist(ArtistId(ArtistNameParser.libraryId(ArtistNameParser.groupKey("Bob"))))
            assertEquals(listOf("Three"), bob?.tracks?.map { it.copy.title })

            assertEquals(listOf("One", "Two"), repository.search("sepehr", hideDuplicates = false).songs.map { it.copy.title })
            assertEquals(listOf("Three"), repository.search("bob", hideDuplicates = false).songs.map { it.copy.title })
            assertEquals(emptyList(), repository.search("نیک", hideDuplicates = false).songs)
            assertEquals(listOf("Sepehr Khalse"), repository.search("sepehr", hideDuplicates = false).artists.map { it.name })
        } finally {
            db.close()
        }
    }

    @Test
    fun externalScanKeepsCompoundNamesAndDropsSiteTags() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val simon = "content://docs/simon"
            val dirty = "content://docs/dirty"
            repository.replaceExternalScan(
                sourceId = "saf:tree",
                presentDocumentUris = setOf(simon, dirty),
                changed = listOf(
                    external(simon, "Duo", "Simon & Garfunkel"),
                    external(dirty, "Night", "01.Sepehr Khalse - نیک موزیک"),
                ),
                nowEpochMs = 4,
            )
            val artists = repository.observeArtists().first()
            assertEquals(listOf("Sepehr Khalse", "Simon & Garfunkel"), artists.map { it.name }.sorted())
            val songs = repository.songs(LibraryQuery(), null, 10).items.associateBy { it.copy.title }
            assertEquals(listOf("Simon & Garfunkel"), songs.getValue("Duo").copy.artists)
            assertEquals(listOf("Sepehr Khalse"), songs.getValue("Night").copy.artists)
            assertNull(artists.find { it.name.contains("نیک") })
        } finally {
            db.close()
        }
    }
}

private fun draft(id: Long, title: String, artist: String) = LocalCopyDraft(
    volumeName = "external",
    mediaStoreId = id,
    title = title,
    artist = artist,
    album = "Ones",
    durationMs = 60_000,
    bitrateBps = 128_000,
    codec = AudioCodec.Mp3,
    lossless = false,
    sizeBytes = 1_000,
    displayPath = "/Music/$title.mp3",
    mtimeEpochMs = 5,
    relativeFolder = "/Music",
)

private fun external(uri: String, title: String, artist: String) = LocalCopyDraft(
    volumeName = "external",
    mediaStoreId = 0,
    title = title,
    artist = artist,
    album = "Ones",
    durationMs = 180_000,
    bitrateBps = null,
    codec = AudioCodec.Mp3,
    lossless = false,
    sizeBytes = 100,
    displayPath = "$title.mp3",
    mtimeEpochMs = 1,
    relativeFolder = "Music/Telegram",
    documentUri = uri,
    sourceId = "saf:tree",
)
