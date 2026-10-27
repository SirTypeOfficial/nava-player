// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.AccountIds
import io.github.sirtypeofficial.nava.model.CopyIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
