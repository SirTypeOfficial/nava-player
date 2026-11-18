// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.os.ParcelFileDescriptor
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.library.LibraryQuery
import io.github.sirtypeofficial.nava.library.LibraryRepositoryImpl
import io.github.sirtypeofficial.nava.library.LocalCopyDraft
import io.github.sirtypeofficial.nava.local.EmbeddedTags
import io.github.sirtypeofficial.nava.local.FileEntry
import io.github.sirtypeofficial.nava.model.AudioCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExternalLibraryIndexerTest {
    @Test
    fun unchangedFileIsNotOpenedAgain() = runBlocking {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val uri = "content://docs/song"
            val entry = FileEntry(
                sourceId = "saf:tree",
                documentId = "song",
                documentUri = uri,
                displayName = "song.mp3",
                relativePath = "Music/Telegram/song.mp3",
                sizeBytes = 10,
                lastModifiedMs = 5,
                mimeType = "audio/mpeg",
            )
            repository.replaceExternalScan(
                sourceId = "saf:tree",
                presentDocumentUris = setOf(uri),
                changed = listOf(
                    LocalCopyDraft(
                        volumeName = "external",
                        mediaStoreId = 0,
                        title = "Song",
                        artist = "Ada",
                        album = "Hits",
                        durationMs = 40_000,
                        bitrateBps = null,
                        codec = AudioCodec.Mp3,
                        lossless = false,
                        sizeBytes = 10,
                        displayPath = "Music/Telegram/song.mp3",
                        mtimeEpochMs = 5,
                        relativeFolder = "Music/Telegram",
                        documentUri = uri,
                        sourceId = "saf:tree",
                    ),
                ),
                nowEpochMs = 1,
            )
            var opened = 0
            val source = object : ExternalAudioSource {
                override val sourceId: String = "saf:tree"
                override fun listFiles(sinceEpochMs: Long): Sequence<FileEntry> = sequenceOf(entry)
                override fun open(entry: FileEntry): ParcelFileDescriptor {
                    opened += 1
                    error("unchanged file was opened")
                }
            }
            ExternalLibraryIndexer(
                repository = repository,
                sources = { listOf(source) },
                readTags = { EmbeddedTags(title = "Song", artist = "Ada", durationMs = 40_000) },
            ).sync()
            assertEquals(0, opened)
            assertEquals(listOf("Song"), repository.songs(LibraryQuery(), null, 10).items.map { it.copy.title })
        } finally {
            db.close()
        }
    }

    @Test
    fun sourceFailingDoesNotStopOtherSourcesFromUpserting() = runBlocking {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val uri1 = "content://docs/song1"
            val entry1 = FileEntry(
                sourceId = "saf:tree",
                documentId = "song1",
                documentUri = uri1,
                displayName = "song1.mp3",
                relativePath = "Music/song1.mp3",
                sizeBytes = 10,
                lastModifiedMs = 5,
                mimeType = "audio/mpeg",
            )
            val uri2 = "content://docs/song2"
            val entry2 = FileEntry(
                sourceId = "saf:bad",
                documentId = "song2",
                documentUri = uri2,
                displayName = "song2.mp3",
                relativePath = "Music/song2.mp3",
                sizeBytes = 20,
                lastModifiedMs = 10,
                mimeType = "audio/mp3",
            )
            repository.replaceExternalScan(
                sourceId = "saf:tree",
                presentDocumentUris = setOf(uri1),
                changed = listOf(
                    LocalCopyDraft(
                        volumeName = "external",
                        mediaStoreId = 0,
                        title = "Song",
                        artist = "Ada",
                        album = "Hits",
                        durationMs = 40_000,
                        bitrateBps = null,
                        codec = AudioCodec.Mp3,
                        lossless = false,
                        sizeBytes = 10,
                        displayPath = "Music/song1.mp3",
                        mtimeEpochMs = 5,
                        relativeFolder = "Music",
                        documentUri = uri1,
                        sourceId = "saf:tree",
                    ),
                ),
                nowEpochMs = 1,
            )
            val report = ExternalLibraryIndexer(
                repository = repository,
                sources = { listOf(
                    object : ExternalAudioSource {
                        override val sourceId = "saf:tree"
                        override fun listFiles(sinceEpochMs: Long): Sequence<FileEntry> = sequenceOf(entry1)
                        override fun open(entry: FileEntry): ParcelFileDescriptor =
                            ParcelFileDescriptor.open(java.io.File.createTempFile("test", ".mp3"), ParcelFileDescriptor.MODE_READ_ONLY)
                    },
                    object : ExternalAudioSource {
                        override val sourceId = "saf:bad"
                        override fun listFiles(sinceEpochMs: Long): Sequence<FileEntry> =
                            throw IllegalStateException("listing failed")
                        override fun open(entry: FileEntry): ParcelFileDescriptor =
                            error("should not be called")
                    }
                ) },
                readTags = { EmbeddedTags(title = "Song", artist = "Ada", durationMs = 40_000) },
            ).sync()
            assertEquals(1, report.failed)
            assertEquals(0, report.upserted)
            assertEquals(0, report.removed)
            assertEquals(1, report.kept)
            assertEquals(listOf("Song"), repository.songs(LibraryQuery(), null, 10).items.map { it.copy.title })
        } finally {
            db.close()
        }
    }

    @Test
    fun sourceThrowingExceptionIsCountedAsFailed() = runBlocking {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val goodSource = object : ExternalAudioSource {
                override val sourceId: String = "saf:good"
                override fun listFiles(sinceEpochMs: Long): Sequence<FileEntry> = sequenceOf(
                    FileEntry(
                        sourceId = "saf:good",
                        documentId = "song",
                        documentUri = "content://docs/song",
                        displayName = "song.mp3",
                        relativePath = "Music/song.mp3",
                        sizeBytes = 10,
                        lastModifiedMs = 5,
                        mimeType = "audio/mpeg",
                    )
                )
                override fun open(entry: FileEntry): ParcelFileDescriptor =
                    error("should not be called in this test")
            }
            val badSource = object : ExternalAudioSource {
                override val sourceId: String = "saf:bad"
                override fun listFiles(sinceEpochMs: Long): Sequence<FileEntry> =
                    throw IllegalStateException("listing failed")
                override fun open(entry: FileEntry): ParcelFileDescriptor =
                    error("should not be called")
            }
            val report = ExternalLibraryIndexer(
                repository = repository,
                sources = { listOf(goodSource, badSource) },
                readTags = { EmbeddedTags(title = "Song", artist = "Ada", durationMs = 40_000) },
            ).sync()
            assertEquals(1, report.failed)
            assertEquals(1, report.upserted)
            assertEquals(0, report.removed)
            assertEquals(1, report.kept)
        } finally {
            db.close()
        }
    }
}
