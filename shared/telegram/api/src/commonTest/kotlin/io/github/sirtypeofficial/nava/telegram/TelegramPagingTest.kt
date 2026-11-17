// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TelegramPagingTest {
    @Test
    fun mergesChatPagesAndDropsDuplicateIds() {
        val merged = mergeTelegramChats(
            listOf(
                listOf(
                    TelegramChat(1, "Jazz", TelegramChatKind.Channel),
                    TelegramChat(2, "Ada", TelegramChatKind.Private),
                ),
                listOf(
                    TelegramChat(2, "Ada again", TelegramChatKind.Group),
                    TelegramChat(3, "Archive", TelegramChatKind.Channel),
                ),
            ),
        )
        assertEquals(listOf(1L, 2L, 3L), merged.map { it.id })
        assertEquals("Ada", merged[1].title)
        assertEquals(TelegramChatKind.Private, merged[1].kind)
    }

    @Test
    fun audioPageKeepsDocumentsInTheWindow() {
        val audio = listOf(track(100), track(90))
        val documents = listOf(
            track(95, mime = "audio/mpeg"),
            track(50, mime = "audio/ogg"),
            track(99, mime = "image/jpeg"),
        )
        val merged = mergeTelegramAudioPage(audio, documents)
        assertEquals(listOf(100L, 95L, 90L), merged.map { it.messageId })
        assertFalse(merged.any { it.messageId == 50L })
        assertFalse(merged.any { it.mimeType == "image/jpeg" })
    }

    @Test
    fun emptyAudioPageStillImportsAudioDocuments() {
        val merged = mergeTelegramAudioPage(
            emptyList(),
            listOf(track(4, mime = "audio/mp4"), track(8, mime = "application/pdf")),
        )
        assertEquals(listOf(4L), merged.map { it.messageId })
    }

    @Test
    fun mimeCheckAcceptsAudioTypesOnly() {
        assertTrue(isTelegramAudioMime("audio/mpeg"))
        assertTrue(isTelegramAudioMime(" AUDIO/mp4 "))
        assertFalse(isTelegramAudioMime("application/pdf"))
        assertFalse(isTelegramAudioMime("audio/"))
    }

    @Test
    fun documentWithAnAudioExtensionIsKeptWhenTheMimeIsGeneric() {
        assertTrue(isTelegramAudioFile("application/octet-stream", "Night.mp3"))
        assertTrue(isTelegramAudioFile("", "Song.FLAC"))
        assertFalse(isTelegramAudioFile("application/octet-stream", "cover.jpg"))
        assertFalse(isTelegramAudioFile("application/pdf", "notes.pdf"))
        assertFalse(isTelegramAudioFile("application/pdf", "song.mp3"))
        assertFalse(isTelegramAudioFile("image/jpeg", "song.mp3"))
        val merged = mergeTelegramAudioPage(
            emptyList(),
            listOf(
                track(4, mime = "application/octet-stream", file = "Night.mp3"),
                track(8, mime = "application/octet-stream", file = "cover.jpg"),
            ),
        )
        assertEquals(listOf(4L), merged.map { it.messageId })
    }
}

private fun track(id: Long, mime: String = "audio/mpeg", file: String = "song.mp3") = TelegramAudio(
    chatId = 1,
    messageId = id,
    fileId = id.toInt(),
    fileUniqueId = "u$id",
    title = "Song $id",
    performer = "",
    durationSec = 1,
    size = 10,
    mimeType = mime,
    fileName = file,
)
