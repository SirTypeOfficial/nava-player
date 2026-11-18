// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.provider.MediaStore
import io.github.sirtypeofficial.nava.database.LibraryMetaKeys
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.LibraryRepositoryImpl
import io.github.sirtypeofficial.nava.library.LocalCopyDraft
import io.github.sirtypeofficial.nava.library.MediaStoreCopy
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.model.ErrorArea
import io.github.sirtypeofficial.nava.model.SanitizedError
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MediaStoreMusicSourceTest {
    @Test
    fun syncInsertsMusicSkipsShortClipsAndDoesNotDuplicate() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        insert(context, "Song A", 60_000)
        insert(context, "Song B", 45_000)
        insert(context, "Short", 10_000)
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val source = MediaStoreMusicSource(
                context = context,
                repository = repository,
                scope = CoroutineScope(Dispatchers.IO),
                now = { 42L },
            )
            val first = source.sync(SyncReason.ColdStart)
            val songs = repository.observeSongs().first()
            assertEquals(2, songs.size)
            assertEquals(2, first.upserted)
            assertTrue(songs.none { it.copy.title == "Short" })
            val second = source.sync(SyncReason.UserRefresh)
            assertEquals(2, repository.observeSongs().first().size)
            assertEquals(0, second.removed)
            assertNotNull(repository.readMeta(LibraryMetaKeys.MEDIASTORE_GENERATION))
        } finally {
            db.close()
        }
    }

    @Test
    fun telegramFolderAudioIsIncludedWhenIsMusicIsZero() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        insert(
            context,
            "Saved",
            60_000,
            isMusic = 0,
            relativePath = "Android/media/org.telegram.messenger/Telegram/Telegram Audio/",
        )
        insert(context, "Clip", 60_000, isMusic = 0, relativePath = "Music/")
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val source = MediaStoreMusicSource(
                context = context,
                repository = repository,
                scope = CoroutineScope(Dispatchers.IO),
                now = { 42L },
            )
            source.sync(SyncReason.ColdStart)
            val songs = repository.observeSongs().first().associateBy { it.copy.title }
            assertEquals(setOf("Saved", "Clip"), songs.keys)
            assertEquals(SourceKind.TelegramDownloaded, songs.getValue("Saved").copy.source)
            assertEquals(SourceKind.MediaStore, songs.getValue("Clip").copy.source)
        } finally {
            db.close()
        }
    }

    @Test
    fun secondSyncDoesNotRehashWhenSizeAndMtimeMatch() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        insert(context, "Song A", 60_000)
        val hashes = AtomicInteger()
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val source = source(context, LibraryRepositoryImpl(db.libraryDao()), hashes)
            source.sync(SyncReason.ColdStart)
            assertEquals(1, hashes.get())
            source.sync(SyncReason.UserRefresh)
            assertEquals(1, hashes.get())
        } finally {
            db.close()
        }
    }

    @Test
    fun changedMtimeRehashes() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val uri = insert(context, "Song A", 60_000)
        val hashes = AtomicInteger()
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val source = source(context, LibraryRepositoryImpl(db.libraryDao()), hashes)
            source.sync(SyncReason.ColdStart)
            assertEquals(1, hashes.get())
            val values = ContentValues().apply { put(MediaStore.Audio.Media.DATE_MODIFIED, 99L) }
            context.contentResolver.update(uri, values, null, null)
            source.sync(SyncReason.UserRefresh)
            assertEquals(2, hashes.get())
        } finally {
            db.close()
        }
    }

    @Test
    fun concurrentSyncsAreSerialized() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        insert(context, "Song A", 60_000)
        val inHash = AtomicInteger()
        val maxInHash = AtomicInteger()
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val source = MediaStoreMusicSource(
                context = context,
                repository = LibraryRepositoryImpl(db.libraryDao()),
                scope = CoroutineScope(Dispatchers.IO),
                io = Dispatchers.IO,
                now = { 42L },
                hashContent = { _, _, _ ->
                    val now = inHash.incrementAndGet()
                    maxInHash.updateAndGet { current -> maxOf(current, now) }
                    Thread.sleep(80)
                    inHash.decrementAndGet()
                    "h"
                },
            )
            coroutineScope {
                awaitAll(
                    async(Dispatchers.IO) { source.sync(SyncReason.ColdStart) },
                    async(Dispatchers.IO) { source.sync(SyncReason.Observer) },
                )
            }
            assertEquals(1, maxInHash.get())
        } finally {
            db.close()
        }
    }

    @Test
    fun failedSyncReportsSanitizedError() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val reporter = RecordingCrashReporter()
            val source = MediaStoreMusicSource(
                context = context,
                repository = object : LibraryRepository by LibraryRepositoryImpl(db.libraryDao()) {
                    override suspend fun loadMediaStoreCopies(): List<MediaStoreCopy> {
                        throw IllegalStateException("content://media/external/audio/9 /storage/Music/secret.mp3")
                    }
                },
                scope = CoroutineScope(Dispatchers.IO),
                now = { 42L },
                crashReporter = reporter,
            )
            val report = source.sync(SyncReason.ColdStart)
            assertEquals(1, report.failed)
            val (area, error) = reporter.nonFatal.single()
            assertEquals(ErrorArea.Scan, area)
            val sanitized = error as SanitizedError
            assertEquals(IllegalStateException::class.java.name, sanitized.originalType)
            assertEquals(IllegalStateException::class.java.name, sanitized.message)
            assertNull(sanitized.cause)
            assertTrue("secret" !in sanitized.toString())
            assertTrue(sanitized.stackTrace.any { it.className.contains("MediaStoreMusicSourceTest") })
            assertTrue(sanitized.stackTrace.none { it.className.endsWith("SanitizedError") })
        } finally {
            db.close()
        }
    }

    @Test
    fun nullDurationAndPublicAudioAreKeptAndUnknownCreditsAreBlank() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        insert(context, "Zero", 0, artist = "<unknown>", album = "<unknown>")
        insert(context, "Book", 60_000, isMusic = 0, isAudiobook = 1, relativePath = "Download/")
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val source = MediaStoreMusicSource(
                context = context,
                repository = repository,
                scope = CoroutineScope(Dispatchers.IO),
                now = { 42L },
                readDuration = { _, _ -> 0L },
            )
            source.sync(SyncReason.ColdStart)
            val songs = repository.observeSongs().first()
            assertEquals(listOf("Book", "Zero"), songs.map { it.copy.title })
            val zero = songs.single { it.copy.title == "Zero" }
            assertTrue(zero.copy.artists.isEmpty())
            assertEquals(null, zero.copy.album)
        } finally {
            db.close()
        }
    }

    @Test
    fun probedShortDurationIsDroppedAndAFailedProbeWithNoSizeIsUnreadable() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        insert(context, "Ringtone", 0, size = 2_000)
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val source = MediaStoreMusicSource(
                context = context,
                repository = repository,
                scope = CoroutineScope(Dispatchers.IO),
                now = { 42L },
                readDuration = { _, _ -> 1_000L },
            )
            source.sync(SyncReason.ColdStart)
            assertTrue(repository.observeSongs().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun coldStartAfterAnEmptyScanStillIndexesNewMusic() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val source = MediaStoreMusicSource(
                context = context,
                repository = repository,
                scope = CoroutineScope(Dispatchers.IO),
                now = { 42L },
                generationOverride = { "stable" },
            )
            source.sync(SyncReason.ColdStart)
            assertTrue(repository.observeSongs().first().isEmpty())
            insert(context, "Later", 60_000)
            source.sync(SyncReason.ColdStart)
            assertEquals(listOf("Later"), repository.observeSongs().first().map { it.copy.title })
        } finally {
            db.close()
        }
    }

    @Test
    fun unchangedFileKeepsReplayGainAndAChangedFileClearsIt() {
        val previous = MediaStoreCopy(
            mediaStoreId = 1,
            sizeBytes = 1_000,
            mtimeEpochMs = 5,
            fastHash = "h",
            copyId = "ms:external:1",
            clusterId = null,
            manualPreferred = false,
            hidden = false,
            addedAtMs = 1,
            trackGainDb = -6.5f,
            trackPeak = 0.8f,
            albumGainDb = -4f,
            albumPeak = 1f,
            replayGainSeen = true,
        )
        val same = planLocalDraft(sampleDraft(), previous)
        assertEquals(-6.5f, same.trackGainDb)
        assertEquals(true, same.replayGainSeen)
        assertEquals("h", same.fastHash)
        val changed = planLocalDraft(sampleDraft().copy(mtimeEpochMs = 9), previous)
        assertNull(changed.trackGainDb)
        assertFalse(changed.replayGainSeen)
        assertFalse(changed.reuseStoredHash)
    }

    @Test
    fun firstPageIsQueryableBeforeTagReadsFinish() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        insert(context, "Song A", 60_000)
        insert(context, "Song B", 60_000)
        val hashed = AtomicBoolean(false)
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            var sawFirstPage = false
            val source = MediaStoreMusicSource(
                context = context,
                repository = repository,
                scope = CoroutineScope(Dispatchers.IO),
                now = { 42L },
                pageSize = 1,
                hashContent = { _, _, _ ->
                    hashed.set(true)
                    "h"
                },
                onPageCommitted = { committed ->
                    if (committed == 1) {
                        sawFirstPage = repository.observeSongs().first().isNotEmpty() && !hashed.get()
                    }
                },
            )
            source.sync(SyncReason.ColdStart)
            assertTrue(sawFirstPage)
            assertEquals(2, repository.observeSongs().first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun cancelKeepsTheCommittedPageAndALaterScanFinishes() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        insert(context, "Song A", 60_000)
        insert(context, "Song B", 60_000)
        val hashes = AtomicInteger()
        val cancelOnce = AtomicBoolean(true)
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        val scanJob = Job(coroutineContext[Job])
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val source = MediaStoreMusicSource(
                context = context,
                repository = repository,
                scope = CoroutineScope(Dispatchers.IO),
                now = { 42L },
                pageSize = 1,
                hashContent = { _, _, _ ->
                    hashes.incrementAndGet()
                    "h"
                },
                onPageCommitted = { committed ->
                    if (committed == 1 && cancelOnce.compareAndSet(true, false)) scanJob.cancel()
                },
            )
            val cancelled = runCatching {
                withContext(scanJob) { source.sync(SyncReason.ColdStart) }
            }
            assertTrue(cancelled.exceptionOrNull() is CancellationException)
            assertTrue(repository.observeSongs().first().isNotEmpty())
            assertEquals(0, hashes.get())
            source.sync(SyncReason.UserRefresh)
            assertTrue(hashes.get() > 0)
            assertEquals(2, repository.observeSongs().first().size)
        } finally {
            scanJob.cancel()
            db.close()
        }
    }

    @Test
    fun observerUpsertsANewFileWithoutRereadingTheOldOne() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        insert(context, "Song A", 60_000)
        val hashes = AtomicInteger()
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val source = source(context, LibraryRepositoryImpl(db.libraryDao()), hashes)
            source.sync(SyncReason.ColdStart)
            assertEquals(1, hashes.get())
            insert(context, "Song B", 60_000)
            source.sync(SyncReason.Observer)
            assertEquals(2, hashes.get())
        } finally {
            db.close()
        }
    }

    @Test
    fun rescanWithUnchangedFilesWritesNoMetadataRows() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        insert(context, "Song A", 60_000)
        insert(context, "Song B", 60_000)
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val source = MediaStoreMusicSource(
                context = context,
                repository = repository,
                scope = CoroutineScope(Dispatchers.IO),
                now = { 42L },
                generationOverride = { "stable" },
            )
            val first = source.sync(SyncReason.ColdStart)
            val songsAfterFirst = repository.observeSongs().first()
            assertEquals(2, songsAfterFirst.size)
            assertEquals(2, first.upserted)
            val second = source.sync(SyncReason.ColdStart)
            assertEquals(0, second.upserted)
            assertEquals(2, repository.observeSongs().first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun userRefreshRewritesAllRows() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        insert(context, "Song A", 60_000)
        insert(context, "Song B", 60_000)
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val source = MediaStoreMusicSource(
                context = context,
                repository = repository,
                scope = CoroutineScope(Dispatchers.IO),
                now = { 42L },
                generationOverride = { "stable" },
            )
            val first = source.sync(SyncReason.ColdStart)
            assertEquals(2, first.upserted)
            val second = source.sync(SyncReason.UserRefresh)
            assertEquals(2, second.upserted)
            assertEquals(2, repository.observeSongs().first().size)
        } finally {
            db.close()
        }
    }
}

private fun sampleDraft() = LocalCopyDraft(
    volumeName = "external",
    mediaStoreId = 1,
    title = "Song",
    artist = "Ada",
    album = "Ones",
    durationMs = 60_000,
    bitrateBps = null,
    codec = AudioCodec.Mp3,
    lossless = false,
    sizeBytes = 1_000,
    displayPath = "/Music/Song.mp3",
    mtimeEpochMs = 5,
    relativeFolder = "/Music",
)

private class RecordingCrashReporter : CrashReporter {
    override val isAvailable: Boolean = true
    val nonFatal = mutableListOf<Pair<ErrorArea, Throwable>>()

    override fun setCollectionEnabled(enabled: Boolean) = Unit

    override fun recordNonFatal(area: ErrorArea, error: Throwable) {
        nonFatal += area to error
    }

    override fun breadcrumb(message: String) = Unit
}

private fun source(
    context: android.content.Context,
    repository: LibraryRepository,
    hashes: AtomicInteger,
) = MediaStoreMusicSource(
    context = context,
    repository = repository,
    scope = CoroutineScope(Dispatchers.IO),
    io = Dispatchers.IO,
    now = { 42L },
    hashContent = { _: ContentResolver, _: Uri, _: Long ->
        hashes.incrementAndGet()
        "h"
    },
)

private fun insert(
    context: android.content.Context,
    title: String,
    durationMs: Long,
    isMusic: Int = 1,
    isAudiobook: Int = 0,
    mime: String = "audio/mpeg",
    relativePath: String = "Music/",
    artist: String = "Ada",
    album: String = "Ones",
    size: Long = 1_000L,
): Uri {
    val values = ContentValues().apply {
        put(MediaStore.Audio.Media.DISPLAY_NAME, "$title.mp3")
        put(MediaStore.Audio.Media.TITLE, title)
        put(MediaStore.Audio.Media.ARTIST, artist)
        put(MediaStore.Audio.Media.ALBUM, album)
        put(MediaStore.Audio.Media.DURATION, durationMs)
        put(MediaStore.Audio.Media.IS_MUSIC, isMusic)
        put(MediaStore.Audio.Media.IS_AUDIOBOOK, isAudiobook)
        put(MediaStore.Audio.Media.MIME_TYPE, mime)
        put(MediaStore.Audio.Media.SIZE, size)
        put(MediaStore.Audio.Media.RELATIVE_PATH, relativePath)
        put(MediaStore.Audio.Media.DATE_MODIFIED, 10L)
    }
    return context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
        ?: error("insert")
}
