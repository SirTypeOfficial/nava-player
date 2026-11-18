// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelegramForkRootsTest {

    @Test
    fun forkRootsFindsUnknownPackageTelegramSubfolders() {
        val listMap = mapOf(
            "/storage/emulated/0/Android/data" to listOf("org.telegram.messenger", "org.example.fork", "com.other.app"),
            "/storage/emulated/0/Android/data/org.example.fork/files/Telegram" to listOf("Telegram Documents"),
            "/storage/emulated/0/Android/media" to listOf("org.example.fork", "com.another.fork"),
            "/storage/emulated/0/Android/media/org.example.fork/Telegram" to listOf("Telegram Files"),
            "/storage/emulated/0/Android/media/com.another.fork/Telegram" to listOf("Telegram Audio"),
        )

        val volumes = listOf("/storage/emulated/0")
        val roots = forkRootsFrom(volumes) { path -> listMap[path] }

        assertTrue("Should contain fork's Telegram Documents from Android/data", roots.contains("/storage/emulated/0/Android/data/org.example.fork/files/Telegram/Telegram Documents"))
        assertTrue("Should contain fork's Telegram Files from Android/media", roots.contains("/storage/emulated/0/Android/media/org.example.fork/Telegram/Telegram Files"))
        assertTrue("Should contain another fork's Telegram Audio from Android/media", roots.contains("/storage/emulated/0/Android/media/com.another.fork/Telegram/Telegram Audio"))

        assertFalse("Should not contain official package org.telegram.messenger", roots.any { it.contains("org.telegram.messenger") })
        assertFalse("Should not contain com.other.app (no Telegram subfolder)", roots.any { it.contains("com.other.app") })
    }
}