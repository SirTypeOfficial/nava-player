// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns

internal object PlaylistFiles {
    fun read(resolver: ContentResolver, uri: Uri): String? = runCatching {
        resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    }.getOrNull()

    fun write(resolver: ContentResolver, uri: Uri, text: String): Boolean = runCatching {
        val stream = resolver.openOutputStream(uri) ?: return false
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        true
    }.getOrDefault(false)

    fun displayName(resolver: ContentResolver, uri: Uri, fallback: String): String {
        val raw = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        return raw.orEmpty().substringBeforeLast('.').trim().ifBlank { fallback }
    }
}
