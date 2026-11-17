// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.ArtistId
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET
import io.github.sirtypeofficial.nava.model.TextFold
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class ExternalLibraryIndexTest {
    @Test
    fun untaggedFilesShareTheUnknownBucketAndFeaturedArtistsAreLinked() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            val plain = "content://docs/plain"
            val feat = "content://docs/feat"
            library.replaceExternalScan(
                sourceId = "saf:tree",
                presentDocumentUris = setOf(plain, feat),
                changed = listOf(
                    draft(plain, "123456_night_drive", title = "", artist = null, album = null),
                    draft(feat, "song.mp3", title = "Real", artist = "Ada feat. Bob", album = "Hits"),
                ),
                nowEpochMs = 10,
            )
            val unknown = library.songs(LibraryQuery(unknownCredits = true), null, 20).items
            assertEquals(listOf("night drive"), unknown.map { it.copy.title })
            assertEquals(UNKNOWN_CREDIT_BUCKET, unknown.single().copy.artists.single())
            val bob = library.artist(ArtistId("artist:" + TextFold.fold("Bob")))
            assertEquals(listOf("Real"), bob?.tracks?.map { it.copy.title })
            val ada = library.artist(ArtistId("artist:" + TextFold.fold("Ada")))
            assertEquals(listOf("Real"), ada?.tracks?.map { it.copy.title })
            library.replaceExternalScan(
                sourceId = "saf:tree",
                presentDocumentUris = setOf(plain),
                changed = emptyList(),
                nowEpochMs = 11,
            )
            assertEquals(listOf("night drive"), library.songs(LibraryQuery(), null, 20).items.map { it.copy.title })
            library.retainExternalSources("saf:", emptySet())
            assertTrue(library.songs(LibraryQuery(), null, 20).items.isEmpty())
        } finally {
            db.close()
        }
    }
}

private fun draft(
    uri: String,
    path: String,
    title: String,
    artist: String?,
    album: String?,
) = LocalCopyDraft(
    volumeName = "external",
    mediaStoreId = 0,
    title = title,
    artist = artist,
    album = album,
    durationMs = 180_000,
    bitrateBps = null,
    codec = AudioCodec.Mp3,
    lossless = false,
    sizeBytes = 100,
    displayPath = path,
    mtimeEpochMs = 1,
    relativeFolder = "Music/Telegram",
    documentUri = uri,
    sourceId = "saf:tree",
)
