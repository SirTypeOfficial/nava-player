// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.AccountIds
import io.github.sirtypeofficial.nava.model.CopyIds
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelegramFileUriTest {
    @Test
    fun localUriStaysAndTelegramUsesTheFileScheme() {
        val local = CopyIds.mediaStore("external", 7)
        assertEquals("content://media/external/audio/media/7", playbackUri(local, 99))
        val telegram = CopyIds.telegram(AccountIds.device, 3, 8)
        assertEquals("nava-tg://file/99", playbackUri(telegram, 99))
        assertNull(playbackUri(telegram, null))
        assertEquals(99, telegramFileId("nava-tg://file/99"))
        assertNull(telegramFileId("content://media/external/audio/media/7"))
    }

    @Test
    fun linkedLocalFileWinsAndAMissingFileFallsThrough() {
        val telegram = CopyIds.telegram(AccountIds.device, 3, 8)
        val content = "content://media/external/audio/media/4"
        assertEquals(content, playbackUri(telegram, 99, content))
        val missing = playbackUri(telegram, 99, "D:/missing/not-a-real-track.mp3")
        assertEquals("nava-tg://file/99", missing)
        val file = File.createTempFile("nava-link", ".mp3")
        try {
            val resolved = playbackUri(telegram, 99, file.absolutePath)
            assertTrue(resolved!!.startsWith("file:"))
        } finally {
            file.delete()
        }
    }
}
