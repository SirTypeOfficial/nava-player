// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.HiddenItemEntity
import io.github.sirtypeofficial.nava.database.LocalAudioEntity
import io.github.sirtypeofficial.nava.database.PinnedFolderEntity
import io.github.sirtypeofficial.nava.database.TrackCopyEntity
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class PinnedFolderRepositoryTest {
    @Test
    fun pinUnpinReorderAndKeepHiddenRows() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val repo = PinnedFolderRepositoryImpl(db.pinnedFolderDao(), db.libraryDao()) { 50L }
            repo.pin("Music/A", PinnedFolderKind.Local, "A")
            repo.pin("Music/B", PinnedFolderKind.Local, "B")
            repo.pin("chat:3", PinnedFolderKind.TelegramGroup, "Channel")
            assertEquals(listOf("Music/A", "Music/B", "chat:3"), repo.observe().first().map { it.key })
            repo.pin("Music/A", PinnedFolderKind.Local, "A renamed")
            val renamed = repo.observe().first().first { it.key == "Music/A" }
            assertEquals("A renamed", renamed.displayName)
            assertEquals(0, renamed.position)
            assertEquals(50L, renamed.pinnedAtMs)
            repo.reorder(listOf("chat:3", "Music/A", "Music/B"))
            assertEquals(listOf("chat:3", "Music/A", "Music/B"), repo.observe().first().map { it.key })
            assertEquals(listOf(0, 1, 2), repo.observe().first().map { it.position })
            repo.unpin("Music/A")
            assertEquals(listOf("chat:3", "Music/B"), repo.observe().first().map { it.key })
            assertEquals(listOf(0, 1), repo.observe().first().map { it.position })
            assertFalse(repo.isPinned("Music/A"))
            assertTrue(repo.isPinned("Music/B"))

            db.libraryDao().upsertCopy(copy("keep"))
            db.libraryDao().upsertLocalAudio(local("keep", "Music/B"))
            db.libraryDao().upsertCopy(copy("secret"))
            db.libraryDao().upsertLocalAudio(local("secret", "Secret"))
            db.libraryDao().insertHidden(HiddenItemEntity(kind = HIDDEN_KIND_FOLDER, key = "Secret", label = "Secret", createdAtMs = 1))
            repo.pin("Secret", PinnedFolderKind.Local, "Secret")
            assertEquals(listOf("chat:3", "Music/B", "Secret"), repo.observe().first().map { it.key })
            assertEquals(listOf("Music/B"), repo.observeShown().first().map { it.key })
            db.pinnedFolderDao().upsert(PinnedFolderEntity("x", "nope", "X", 9, 1))
            assertTrue(repo.observe().first().none { it.key == "x" })
        } finally {
            db.close()
        }
    }

    @Test
    fun shownPinnedDropsKeysThatAreNotVisible() {
        val pins = listOf(
            PinnedFolder("keep", PinnedFolderKind.Local, "Keep", 0, 1),
            PinnedFolder("gone", PinnedFolderKind.Local, "Gone", 1, 2),
        )
        assertEquals(listOf("keep"), shownPinned(pins, setOf("keep")).map { it.key })
    }
}

private fun copy(id: String) = TrackCopyEntity(
    id = id,
    accountScope = "device",
    title = id,
    artistDisplay = "Ada",
    albumDisplay = null,
    durationMs = 60_000,
    bitrateBps = null,
    codec = "Mp3",
    lossless = false,
    sizeBytes = 10,
    fastHash = null,
    sourceKind = "mediaStore",
    clusterId = null,
    manualPreferred = false,
    hidden = false,
    addedAtMs = 1,
    updatedAtMs = 1,
)

private fun local(id: String, folder: String) = LocalAudioEntity(
    copyId = id,
    locatorKind = "mediaStore",
    mediaStoreId = 1,
    volumeName = "external",
    documentUri = null,
    displayPath = "/$folder/$id.mp3",
    sizeBytes = 10,
    mtimeMs = 1,
    relativeFolder = folder,
    safRootId = null,
)
