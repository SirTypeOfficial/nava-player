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
import io.github.sirtypeofficial.nava.local.SyncReason
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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

private fun insert(context: android.content.Context, title: String, durationMs: Long): Uri {
    val values = ContentValues().apply {
        put(MediaStore.Audio.Media.DISPLAY_NAME, "$title.mp3")
        put(MediaStore.Audio.Media.TITLE, title)
        put(MediaStore.Audio.Media.ARTIST, "Ada")
        put(MediaStore.Audio.Media.ALBUM, "Ones")
        put(MediaStore.Audio.Media.DURATION, durationMs)
        put(MediaStore.Audio.Media.IS_MUSIC, 1)
        put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
        put(MediaStore.Audio.Media.SIZE, 1_000L)
        put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/")
        put(MediaStore.Audio.Media.DATE_MODIFIED, 10L)
    }
    return context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
        ?: error("insert")
}
