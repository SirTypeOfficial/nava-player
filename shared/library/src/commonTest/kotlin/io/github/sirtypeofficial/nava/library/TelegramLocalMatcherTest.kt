// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TelegramLocalMatcherTest {
    @Test
    fun exactSizeAndFileNameIsStrongIncludingDuplicateSuffixes() {
        val audio = audio(size = 100, fileName = "Night.mp3")
        val match = TelegramLocalMatcher.match(
            audio,
            listOf(candidate("a", name = "night (1).MP3", size = 100), candidate("b", name = "other.mp3", size = 100)),
        )
        assertEquals(MatchStrength.Strong, match.strength)
        assertEquals("a", match.candidateId)
        assertEquals("file-name", match.reason)

        val underscored = TelegramLocalMatcher.match(
            audio(size = 100, fileName = "Night_1.mp3"),
            listOf(candidate("disk", name = "night.mp3", size = 100)),
        )
        assertEquals("disk", underscored.candidateId)
        assertEquals("file-name", underscored.reason)
    }

    @Test
    fun nfcAndPersianFileNamesMatch() {
        val composed = "آهنگ.mp3"
        val match = TelegramLocalMatcher.match(
            audio(size = 8, fileName = composed),
            listOf(candidate("fa", name = composed, size = 8, path = "/Telegram Audio/$composed")),
        )
        assertEquals("fa", match.candidateId)
        val accent = TelegramLocalMatcher.match(
            audio(size = 8, fileName = "Cafe\u0301.mp3"),
            listOf(candidate("accent", name = "café.mp3", size = 8)),
        )
        assertEquals("accent", accent.candidateId)
        assertEquals("file-name", accent.reason)
    }

    @Test
    fun sizeDurationAndTitleIsStrongWithoutTheFileName() {
        val match = TelegramLocalMatcher.match(
            audio(size = 50, fileName = "voice.ogg", title = "Night", performer = "Ada", durationSec = 180),
            listOf(
                candidate(
                    "disk",
                    name = "other.mp3",
                    size = 50,
                    title = "night",
                    artist = "ada",
                    durationMs = 181_000,
                ),
            ),
        )
        assertEquals(MatchStrength.Strong, match.strength)
        assertEquals("disk", match.candidateId)
        assertEquals("size-duration-title", match.reason)
    }

    @Test
    fun singleSizeAndDurationIsProbable() {
        val match = TelegramLocalMatcher.match(
            audio(size = 50, fileName = "voice.ogg", title = "Nope", performer = "Nope", durationSec = 180),
            listOf(candidate("only", name = "else.mp3", size = 50, title = "Different", durationMs = 180_000)),
        )
        assertEquals(MatchStrength.Probable, match.strength)
        assertEquals("only", match.candidateId)
        assertEquals("size-duration-only", match.reason)
    }

    @Test
    fun differentSizeNeverMatches() {
        val match = TelegramLocalMatcher.match(
            audio(size = 50, fileName = "Night.mp3", title = "Night", performer = "Ada", durationSec = 180),
            listOf(
                candidate(
                    "disk",
                    name = "Night.mp3",
                    size = 51,
                    title = "Night",
                    artist = "Ada",
                    durationMs = 180_000,
                ),
            ),
        )
        assertEquals(MatchStrength.None, match.strength)
        assertNull(match.candidateId)
        assertEquals("different-size", match.reason)
    }

    @Test
    fun headHashBreaksATieBeforeTheTelegramFolder() {
        val audio = audio(size = 80, fileName = "Night.mp3")
        val head = TelegramLocalMatcher.headHash(80, ByteArray(16) { 7 })
        val other = TelegramLocalMatcher.headHash(80, ByteArray(16) { 1 })
        val match = TelegramLocalMatcher.match(
            audio,
            listOf(
                candidate("folder", name = "Night (1).mp3", size = 80, telegram = true, hash = other),
                candidate("hash", name = "night.mp3", size = 80, telegram = false, hash = head),
            ),
            remoteHeadHash = head,
        )
        assertEquals("hash", match.candidateId)
        assertEquals("head-hash", match.reason)
        assertEquals(MatchStrength.Strong, match.strength)
    }

    @Test
    fun telegramFolderWinsWhenHashesAreMissing() {
        val match = TelegramLocalMatcher.match(
            audio(size = 80, fileName = "Night.mp3"),
            listOf(
                candidate("music", name = "Night.mp3", size = 80, telegram = false),
                candidate("saved", name = "night_1.mp3", size = 80, telegram = true),
            ),
        )
        assertEquals("saved", match.candidateId)
        assertEquals("telegram-folder", match.reason)
    }

    @Test
    fun severalEqualCandidatesStayAmbiguous() {
        val match = TelegramLocalMatcher.match(
            audio(size = 80, fileName = "Night.mp3"),
            listOf(
                candidate("a", name = "Night.mp3", size = 80),
                candidate("b", name = "Night (2).mp3", size = 80),
            ),
        )
        assertEquals(MatchStrength.Ambiguous, match.strength)
        assertNull(match.candidateId)
        assertEquals("ambiguous", match.reason)
    }

    @Test
    fun durationFarApartIsNotProbable() {
        val match = TelegramLocalMatcher.match(
            audio(size = 10, fileName = "a.mp3", durationSec = 10),
            listOf(candidate("only", name = "b.mp3", size = 10, durationMs = 40_000)),
        )
        assertEquals(MatchStrength.None, match.strength)
        assertEquals("duration", match.reason)
    }
}

private fun audio(
    size: Long,
    fileName: String,
    title: String = "Song",
    performer: String = "Ada",
    durationSec: Int = 180,
) = TelegramAudio(
    chatId = 1,
    messageId = 2,
    fileId = 3,
    fileUniqueId = "u",
    title = title,
    performer = performer,
    durationSec = durationSec,
    size = size,
    mimeType = "audio/mpeg",
    fileName = fileName,
)

private fun candidate(
    id: String,
    name: String,
    size: Long,
    title: String = "Song",
    artist: String = "Ada",
    durationMs: Long = 180_000,
    path: String = "/Music/$name",
    hash: String? = null,
    telegram: Boolean = false,
) = LocalCandidate(
    id = id,
    displayName = name,
    sizeBytes = size,
    durationMs = durationMs,
    title = title,
    artist = artist,
    path = path,
    headHash = hash,
    telegramDownload = telegram,
)
