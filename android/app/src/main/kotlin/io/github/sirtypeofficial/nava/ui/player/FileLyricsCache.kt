// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import io.github.sirtypeofficial.nava.settings.LyricsResultStore
import io.github.sirtypeofficial.nava.settings.StoredLyrics
import io.github.sirtypeofficial.nava.settings.decodeStoredLyrics
import io.github.sirtypeofficial.nava.settings.encodeStoredLyrics
import java.io.File
import kotlinx.coroutines.CancellationException

class FileLyricsCache(
    private val directory: File,
) : LyricsResultStore {
    override fun read(key: String): StoredLyrics? {
        val file = fileFor(key)
        if (!file.isFile) return null
        return try {
            decodeStoredLyrics(file.readText(Charsets.UTF_8))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }

    override fun write(key: String, value: StoredLyrics) {
        directory.mkdirs()
        val file = fileFor(key)
        val tmp = File(directory, file.name + ".tmp")
        tmp.writeText(encodeStoredLyrics(value), Charsets.UTF_8)
        if (file.exists() && !file.delete()) {
            file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
            return
        }
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }

    private fun fileFor(key: String): File {
        val name = key.filter { it.isDigit() || it in 'a'..'f' }.ifEmpty { "empty" }
        return File(directory, name)
    }
}
