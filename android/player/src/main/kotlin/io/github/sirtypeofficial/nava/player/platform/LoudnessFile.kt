// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.player.LoudnessEntry
import io.github.sirtypeofficial.nava.player.LoudnessStore
import io.github.sirtypeofficial.nava.player.decodeLoudnessLog
import io.github.sirtypeofficial.nava.player.encodeLoudnessLog
import io.github.sirtypeofficial.nava.player.rememberLoudness
import java.io.File

const val LOUDNESS_FILE_NAME = "loudness.txt"

class FileLoudnessStore(
    private val file: File,
) : LoudnessStore {
    private var entries: List<LoudnessEntry>? = null

    override fun get(mediaId: String): Double? = synchronized(this) {
        if (mediaId.isEmpty()) return null
        load()
        entries?.lastOrNull { it.mediaId == mediaId }?.lufs
    }

    override fun remember(mediaId: String, lufs: Double) = synchronized(this) {
        load()
        val next = rememberLoudness(entries.orEmpty(), mediaId, lufs)
        entries = next
        val parent = file.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        val encoded = encodeLoudnessLog(next)
        if (encoded.isEmpty()) {
            if (file.exists()) file.delete()
            return
        }
        val tmp = File(parent, "${file.name}.tmp")
        tmp.writeText(encoded)
        if (!tmp.renameTo(file)) {
            file.writeText(encoded)
            tmp.delete()
        }
    }

    private fun load() {
        if (entries != null) return
        entries = if (file.isFile) decodeLoudnessLog(file.readText()) else emptyList()
    }
}
