// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.PlaylistEntity
import io.github.sirtypeofficial.nava.database.PlaylistEntryEntity
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.AudioCodec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class HiddenLibraryTest {
    @Test
    fun hideAndUnhideAndAFolderHidesSubfolders() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            repository.replaceMediaStoreScan(
                listOf(
                    draft(1, "Inside", "Music/Telegram"),
                    draft(2, "Nested", "Music/Telegram/Voice"),
                    draft(3, "Other", "Music/Other"),
                ),
                "g",
                10,
            )
            repository.hideFolder("Music/Telegram", "Telegram")
            assertEquals(listOf("Other"), repository.songs(LibraryQuery(), null, 10).items.map { it.copy.title })
            assertEquals(listOf("Music/Other"), repository.observeFolders().first())
            assertEquals(1, repository.observeAlbums().first().single().trackCount)
            repository.unhide(HIDDEN_KIND_FOLDER, "Music/Telegram")
            assertEquals(3, repository.songs(LibraryQuery(), null, 10).items.size)
            repository.hideSong("ms:external:3", 3, "Other")
            assertEquals("ms:3", repository.observeHidden().first().single().key)
            assertFalse(repository.songs(LibraryQuery(), null, 10).items.any { it.copy.title == "Other" })
            assertTrue(db.libraryDao().track("ms:external:3") != null)
            repository.unhide(HIDDEN_KIND_SONG, "ms:3")
            assertTrue(repository.observeHidden().first().isEmpty())
            assertTrue(repository.songs(LibraryQuery(), null, 10).items.any { it.copy.title == "Other" })
            repository.hideSong("ms:external:3", 3, "Other")
            repository.unhideAll()
            assertEquals(3, repository.songs(LibraryQuery(), null, 10).items.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun hiddenSongLeavesSearchHomeAndSmartPlaylistsButStaysOnAPlaylist() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repository = LibraryRepositoryImpl(db.libraryDao())
            repository.replaceMediaStoreScan(
                listOf(draft(1, "Secret", "Music"), draft(2, "Open", "Music")),
                "g",
                10,
            )
            db.playlistDao().insertPlaylist(PlaylistEntity("p", "Mine", 1, 1))
            db.playlistDao().insertEntry(PlaylistEntryEntity("p", 0, "ms:external:1", "ms:external:1", "/Music/Secret.mp3"))
            repository.hideSong("ms:external:1", 1, "Secret")
            assertTrue(repository.search("Secret", hideDuplicates = false).songs.isEmpty())
            assertEquals(listOf("Open"), repository.search("Open", hideDuplicates = false).songs.map { it.copy.title })
            val home = HomeRepositoryImpl(db.libraryDao(), db.playlistDao(), { 20_000L }, db.pinnedFolderDao()).load(0)
            val shown = home.shelves.flatMap { shelf -> shelf.items }.filterIsInstance<HomeItem.Track>().map { it.copyId }
            assertFalse(shown.contains("ms:external:1"))
            assertTrue(shown.contains("ms:external:2"))
            val smart = SmartPlaylists(
                dao = db.playlistDao(),
                clock = { 20_000L },
                indexedCopyIds = { repository.indexedCopyIds() },
            )
            assertEquals(listOf("ms:external:2"), smart.recentlyAdded().map { it.copyId })
            assertEquals(1, db.playlistDao().entries("p").size)
            assertTrue("ms:external:1" in repository.hiddenCopyIds())
        } finally {
            db.close()
        }
    }
}

private fun draft(id: Long, title: String, folder: String) = LocalCopyDraft(
    volumeName = "external",
    mediaStoreId = id,
    title = title,
    artist = "Ada",
    album = "Ones",
    durationMs = 60_000,
    bitrateBps = null,
    codec = AudioCodec.Mp3,
    lossless = false,
    sizeBytes = 1_000 + id,
    displayPath = "/$folder/$title.mp3",
    mtimeEpochMs = id,
    relativeFolder = folder,
)
