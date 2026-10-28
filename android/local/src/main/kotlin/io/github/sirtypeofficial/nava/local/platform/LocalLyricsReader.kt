// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.settings.TrackLyricsReader
import io.github.sirtypeofficial.nava.settings.lyricsTextFromBytes
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.CancellationException

private const val LYRICS_WINDOW = 262_144

internal class LocalLyricsReader(
    private val head: (String, String) -> ByteArray?,
) : TrackLyricsReader {
    override suspend fun read(source: SourceKind, copyId: String, displayPath: String): String? {
        if (source == SourceKind.Telegram) return null
        readSidecarText(displayPath)?.let { return it }
        val bytes = head(copyId, displayPath) ?: return null
        return lyricsTextFromBytes(bytes)
    }
}

fun localLyricsReader(resolver: ContentResolver): TrackLyricsReader =
    LocalLyricsReader { copyId, path -> readTrackHead(resolver, copyId, path) }

internal fun readSidecarText(displayPath: String): String? {
    if (displayPath.isBlank() || displayPath.startsWith("content:")) return null
    val audio = File(displayPath)
    val parent = audio.parentFile ?: return null
    val dot = audio.name.lastIndexOf('.')
    val base = if (dot > 0) audio.name.substring(0, dot) else audio.name
    if (base.isBlank()) return null
    for (suffix in arrayOf("lrc", "LRC")) {
        val side = File(parent, "$base.$suffix")
        if (side.name.equals(audio.name, ignoreCase = true)) continue
        if (!side.isFile) continue
        val length = side.length()
        if (length <= 0L || length > LYRICS_WINDOW) continue
        try {
            return side.readText(Charsets.UTF_8)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            continue
        }
    }
    return null
}

internal fun readTrackHead(resolver: ContentResolver, copyId: String, displayPath: String): ByteArray? {
    val uri = mediaStoreUriForCopy(copyId)
        ?: displayPath.takeIf { it.startsWith("content:") }?.let(Uri::parse)
    if (uri != null) return openHead(resolver, uri)
    if (displayPath.isBlank() || displayPath.startsWith("content:")) return null
    val file = File(displayPath)
    if (!file.isFile) return null
    return try {
        file.inputStream().use { readUpTo(it, LYRICS_WINDOW) }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}

private fun openHead(resolver: ContentResolver, uri: Uri): ByteArray? = try {
    resolver.openInputStream(uri)?.use { readUpTo(it, LYRICS_WINDOW) }
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}

private fun mediaStoreUriForCopy(copyId: String): Uri? {
    if (!copyId.startsWith("ms:")) return null
    val rest = copyId.removePrefix("ms:")
    val split = rest.lastIndexOf(':')
    if (split <= 0) return null
    val volume = rest.substring(0, split)
    val id = rest.substring(split + 1).toLongOrNull() ?: return null
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Audio.Media.getContentUri(volume)
    } else {
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }
    return ContentUris.withAppendedId(collection, id)
}

private fun readUpTo(input: InputStream, count: Int): ByteArray {
    val buffer = ByteArray(count)
    var offset = 0
    while (offset < count) {
        val read = input.read(buffer, offset, count - offset)
        if (read < 0) break
        offset += read
    }
    return if (offset == count) buffer else buffer.copyOf(offset)
}
