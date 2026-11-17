// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.os.DeadObjectException
import android.os.ParcelFileDescriptor
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.library.LibraryQuery
import io.github.sirtypeofficial.nava.library.LibraryRepositoryImpl
import io.github.sirtypeofficial.nava.library.LocalCopyDraft
import io.github.sirtypeofficial.nava.local.AudioCandidateRecord
import io.github.sirtypeofficial.nava.local.EmbeddedTags
import io.github.sirtypeofficial.nava.local.FileEntry
import io.github.sirtypeofficial.nava.local.shizukuPlaybackUri
import io.github.sirtypeofficial.nava.model.AudioCodec
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ShizukuAudioTest {
    private val root = "/storage/emulated/0/Android/data/org.telegram.messenger/files/Telegram"

    @After
    fun resetGate() {
        ShizukuAudioGate.resetForTest()
    }

    @Test
    fun openerRejectsTraversalSymlinksOtherPackagesAndADeadBinder() {
        val song = "$root/Telegram Audio/song.mp3"
        val link = "$root/Telegram Audio/link.mp3"
        val outside = "/data/data/com.other/secret.mp3"
        val links = mapOf(link to outside)
        fun canonical(path: String): String = links[path] ?: lexicalCanonical(path)
        val file = File.createTempFile("nava-shizuku", ".bin")
        file.writeBytes(byteArrayOf(1, 2, 3))
        var opened: String? = null
        val ok = openTelegramDownload(song, alive = true, canonical = ::canonical) { path ->
            opened = path
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        }
        assertNotNull(ok)
        assertEquals(song, opened)
        ok!!.close()
        assertNull(openTelegramDownload("$root/../../org.telegram.plus/x.mp3", true, ::canonical) { error("opened") })
        assertNull(openTelegramDownload(link, true, ::canonical) { error("opened") })
        val plus = "/storage/emulated/0/Android/data/org.telegram.plus/files/Telegram/a.mp3"
        val plusOpened = openTelegramDownload(plus, true, ::canonical) { openedPath ->
            opened = openedPath
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        }
        assertNotNull(plusOpened)
        assertEquals(plus, opened)
        plusOpened!!.close()
        assertNull(
            openTelegramDownload(
                "/storage/emulated/0/Android/data/org.telegram.messenger.evil/files/Telegram/a.mp3",
                true,
                ::canonical,
            ) { error("opened") },
        )
        assertNull(openTelegramDownload(song, alive = false, canonical = ::canonical) { error("opened") })
        assertNull(openTelegramDownload(song, true, ::canonical) { throw DeadObjectException() })
        file.delete()
    }

    @Test
    fun listingPagesAndForwardsTheModifiedSince() {
        var since = -1L
        val bridge = object : TelegramAudioBridge {
            override val alive: Boolean = true
            override fun list(roots: List<String>, sinceMillis: Long, offset: Int, limit: Int): List<AudioCandidateRecord> {
                since = sinceMillis
                return when (offset) {
                    0 -> listOf(candidate(0), candidate(1))
                    else -> listOf(candidate(2))
                }
            }
            override fun open(path: String): ParcelFileDescriptor = error("not opened")
        }
        val listed = ShizukuTelegramSource(bridge, pageSize = 2).listFiles(15L).toList()
        assertEquals(15L, since)
        assertEquals(listOf("a0", "a1", "a2"), listed.map { it.displayName })
        assertTrue(listed.all { it.mimeType == null && it.sourceId == "shizuku" })
        assertEquals("Telegram Audio/a0", listed.first().relativePath)
    }

    @Test
    fun unboundServiceDoesNotList() {
        val bridge = object : TelegramAudioBridge {
            override val alive: Boolean = false
            override fun list(roots: List<String>, sinceMillis: Long, offset: Int, limit: Int): List<AudioCandidateRecord> =
                error("listed")
            override fun open(path: String): ParcelFileDescriptor = error("opened")
        }
        assertThrows(DeadObjectException::class.java) {
            ShizukuTelegramSource(bridge).listFiles(0L).toList()
        }
    }

    @Test
    fun disconnectedGateDoesNotAddASource() {
        ShizukuAudioGate.resetForTest()
        assertTrue(shizukuSourceIfReady(RuntimeEnvironment.getApplication()).isEmpty())
    }

    @Test
    fun connectedGateAddsTheSourceWithoutListing() {
        ShizukuAudioGate.setReadyForTest(true)
        val sources = shizukuSourceIfReady(RuntimeEnvironment.getApplication())
        assertEquals("shizuku", sources.single().sourceId)
    }

    @Test
    fun extensionLessAudioIsKeptFromMagicBytesAndPlainTextIsDropped() = runBlocking {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val audio = temp("ID3".encodeToByteArray() + ByteArray(16))
            val text = temp("HELLO".encodeToByteArray())
            val source = object : ExternalAudioSource {
                override val sourceId: String = "shizuku"
                override fun listFiles(sinceEpochMs: Long): Sequence<FileEntry> = sequenceOf(
                    entry("voice", audio),
                    entry("notes", text),
                )
                override fun open(entry: FileEntry): ParcelFileDescriptor {
                    val file = if (entry.displayName == "voice") audio else text
                    return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                }
            }
            ExternalLibraryIndexer(repository = repository, sources = { listOf(source) }).sync()
            assertEquals(listOf("voice"), repository.songs(LibraryQuery(), null, 10).items.map { it.copy.title })
        } finally {
            db.close()
        }
    }

    @Test
    fun deadBinderLeavesTracksListed() = runBlocking {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            val uri = shizukuPlaybackUri("$root/Telegram Audio/song.mp3")
            repository.replaceExternalScan(
                sourceId = "shizuku",
                presentDocumentUris = setOf(uri),
                changed = listOf(draft(uri)),
                nowEpochMs = 1,
            )
            val source = object : ExternalAudioSource {
                override val sourceId: String = "shizuku"
                override fun listFiles(sinceEpochMs: Long): Sequence<FileEntry> = throw DeadObjectException()
                override fun open(entry: FileEntry): ParcelFileDescriptor = error("opened")
            }
            ExternalLibraryIndexer(
                repository = repository,
                sources = { listOf(source) },
                readTags = { EmbeddedTags(title = "Song", artist = "Ada", durationMs = 40_000) },
            ).sync()
            assertEquals(listOf("Song"), repository.songs(LibraryQuery(), null, 10).items.map { it.copy.title })
        } finally {
            db.close()
        }
    }

    private fun candidate(index: Int) = AudioCandidateRecord("$root/Telegram Audio/a$index", 8, 20)

    private fun entry(name: String, file: File): FileEntry {
        val path = "$root/Telegram Audio/$name"
        return FileEntry(
            sourceId = "shizuku",
            documentId = path,
            documentUri = shizukuPlaybackUri(path),
            displayName = name,
            relativePath = "Telegram Audio/$name",
            sizeBytes = file.length(),
            lastModifiedMs = 5,
            mimeType = null,
        )
    }

    private fun draft(uri: String) = LocalCopyDraft(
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
        displayPath = "Telegram Audio/song.mp3",
        mtimeEpochMs = 5,
        relativeFolder = "Telegram Audio",
        documentUri = uri,
        sourceId = "shizuku",
    )

    private fun temp(bytes: ByteArray): File = File.createTempFile("nava-audio", ".bin").apply {
        writeBytes(bytes)
        deleteOnExit()
    }
}

private fun lexicalCanonical(path: String): String {
    val parts = ArrayDeque<String>()
    path.replace('\\', '/').split('/').forEach { segment ->
        when (segment) {
            "", "." -> Unit
            ".." -> if (parts.isNotEmpty()) parts.removeLast()
            else -> parts.addLast(segment)
        }
    }
    return "/" + parts.joinToString("/")
}
