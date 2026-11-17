// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

enum class LyricsSource {
    OfflineOnly,
    OfflineAndOnline,
}

fun LyricsSource.storageKey(): String = when (this) {
    LyricsSource.OfflineOnly -> "offline"
    LyricsSource.OfflineAndOnline -> "online"
}

fun lyricsSourceOf(value: String?): LyricsSource = when (value) {
    "online" -> LyricsSource.OfflineAndOnline
    else -> LyricsSource.OfflineOnly
}
