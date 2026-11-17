// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import kotlin.test.Test
import kotlin.test.assertEquals

class TelegramFileTitleTest {
    @Test
    fun stripsExtensionTimestampAndUnderscores() {
        assertEquals("hello world", titleFromFileName("1234567890_hello_world.mp3"))
        assertEquals("song", titleFromFileName("Music/Telegram/song.mp3"))
        assertEquals("my song", titleFromFileName("my_song"))
        assertEquals("Voice", titleFromFileName("2024-01-02_12-30-00_Voice.ogg"))
        assertEquals("Night", titleFromFileName("123456_Night"))
    }
}
