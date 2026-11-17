// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.AudioCodec
import io.github.sirtypeofficial.nava.model.SourceFilter
import io.github.sirtypeofficial.nava.model.SourceKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class TelegramLocalCopyDedupeTest {
    @Test
    fun musicFolderCopyAndTelegramCopyCollapseToTheTelegramRow() = runTest {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val library = LibraryRepositoryImpl(db.libraryDao())
            val music = "/storage/emulated/0/Music/Amir Tataloo/Night.mp3"
            val telegram = "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Audio/Night.mp3"
            val uri = "content://io.github.sirtypeofficial.nava.telegram.audio/file?path=night"
            library.replaceMediaStoreScan(
                listOf(draft(music, "Music/Amir Tataloo", mediaStoreId = 7)),
                "gen",
                1L,
            )
            library.replaceExternalScan(
                sourceId = "shizuku",
                presentDocumentUris = setOf(uri),
                changed = listOf(
                    draft(telegram, telegram.substringBeforeLast('/'), mediaStoreId = 0).copy(
                        documentUri = uri,
                        sourceId = "shizuku",
                    ),
                ),
                nowEpochMs = 2L,
            )
            val telegramRows = library.songs(LibraryQuery(filter = SourceFilter.Telegram), null, 10).items
            assertEquals(1, telegramRows.size)
            assertEquals(SourceKind.TelegramDownloaded, telegramRows.single().copy.source)
            assertTrue(telegramRows.none { it.folder.contains("Amir") || it.locatorSummary.contains("Amir") })
            val hidden = library.songs(LibraryQuery(hideDuplicates = true), null, 10).items
            assertEquals(listOf(SourceKind.TelegramDownloaded), hidden.map { it.copy.source })
        } finally {
            db.close()
        }
    }

    private fun draft(path: String, folder: String, mediaStoreId: Long) = LocalCopyDraft(
        volumeName = "external",
        mediaStoreId = mediaStoreId,
        title = "Night",
        artist = "Ada",
        album = "Hits",
        durationMs = 180_000,
        bitrateBps = null,
        codec = AudioCodec.Mp3,
        lossless = false,
        sizeBytes = 8_000,
        displayPath = path,
        mtimeEpochMs = 5,
        relativeFolder = folder,
    )
}
