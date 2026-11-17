// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram

fun mergeTelegramChats(pages: Iterable<List<TelegramChat>>): List<TelegramChat> {
    val seen = HashSet<Long>()
    val out = ArrayList<TelegramChat>()
    for (page in pages) {
        for (chat in page) {
            if (seen.add(chat.id)) out.add(chat)
        }
    }
    return out
}

/**
 * Audio messages plus audio-mime documents that sit in the same id window.
 * Older documents stay for a later page so the cursor does not skip audio.
 * An empty audio page returns the audio documents so a chat of files still imports.
 */
fun mergeTelegramAudioPage(audio: List<TelegramAudio>, documents: List<TelegramAudio>): List<TelegramAudio> {
    val extra = documents.filter { isTelegramAudioFile(it.mimeType, it.fileName) }
    val merged = if (audio.isEmpty()) {
        extra
    } else {
        val oldest = audio.minOf { it.messageId }
        audio + extra.filter { it.messageId >= oldest }
    }
    return merged.distinctBy { it.messageId }.sortedByDescending { it.messageId }
}
