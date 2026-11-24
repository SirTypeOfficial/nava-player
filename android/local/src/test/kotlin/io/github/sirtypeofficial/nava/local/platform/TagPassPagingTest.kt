// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.content.ContentValues
import android.provider.MediaStore
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.library.LibraryRepositoryImpl
import io.github.sirtypeofficial.nava.local.SyncReason
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Pre-written acceptance test for 0.8.5 item p4a (owner backlog #4, first index speed).
 * The tag/hash pass (phase 2) must save its work page by page, so a first index that is
 * interrupted (app killed, scan cancelled) does not re-read every file again next time.
 * Agents must not edit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TagPassPagingTest {
    @Test
    fun interruptedTagPassKeepsFinishedPagesAndTheNextScanOnlyReadsTheRest() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        listOf("Paged One", "Paged Two", "Paged Three").forEach { insertPagedSong(context, it) }
        val hashes = AtomicInteger()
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
                tagParallelism = 1,
                hashContent = { _, _, _ ->
                    if (hashes.incrementAndGet() == 2) scanJob.cancel()
                    "h"
                },
            )
            val first = runCatching { withContext(scanJob) { source.sync(SyncReason.ColdStart) } }
            assertTrue(first.exceptionOrNull() is CancellationException)
            assertEquals(3, repository.observeSongs().first().size)
            val firstRun = hashes.get()

            source.sync(SyncReason.Observer)
            val secondRun = hashes.get() - firstRun
            assertTrue("second scan re-read $secondRun files; finished pages must be kept", secondRun in 1..2)
            assertTrue(repository.loadMediaStoreCopies().all { it.fastHash == "h" })
        } finally {
            scanJob.cancel()
            db.close()
        }
    }

    @Test
    fun aFullTagPassStillHashesEveryFileOnce() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        listOf("Whole One", "Whole Two", "Whole Three", "Whole Four").forEach { insertPagedSong(context, it) }
        val hashes = AtomicInteger()
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val source = MediaStoreMusicSource(
                context = context,
                repository = repository,
                scope = CoroutineScope(Dispatchers.IO),
                now = { 42L },
                pageSize = 3,
                hashContent = { _, _, _ ->
                    hashes.incrementAndGet()
                    "h"
                },
            )
            source.sync(SyncReason.ColdStart)
            assertEquals(4, hashes.get())
            assertEquals(4, repository.observeSongs().first().size)
            assertTrue(repository.loadMediaStoreCopies().all { it.fastHash == "h" })
            source.sync(SyncReason.Observer)
            assertEquals(4, hashes.get())
        } finally {
            db.close()
        }
    }
}

private fun insertPagedSong(context: android.content.Context, title: String) {
    val values = ContentValues().apply {
        put(MediaStore.Audio.Media.DISPLAY_NAME, "$title.mp3")
        put(MediaStore.Audio.Media.TITLE, title)
        put(MediaStore.Audio.Media.ARTIST, "Ada")
        put(MediaStore.Audio.Media.ALBUM, "Ones")
        put(MediaStore.Audio.Media.DURATION, 60_000L)
        put(MediaStore.Audio.Media.IS_MUSIC, 1)
        put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
        put(MediaStore.Audio.Media.SIZE, 1_000L)
        put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/")
        put(MediaStore.Audio.Media.DATE_MODIFIED, 10L)
    }
    context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: error("insert")
}
