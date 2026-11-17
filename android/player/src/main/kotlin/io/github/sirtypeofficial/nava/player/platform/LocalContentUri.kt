// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.content.Context
import android.net.Uri
import io.github.sirtypeofficial.nava.model.CopyId
import java.io.File
import kotlinx.coroutines.CancellationException

fun localContentUri(copyId: CopyId): String? {
    val value = copyId.value
    if (!value.startsWith("ms:")) return null
    val rest = value.removePrefix("ms:")
    val id = rest.substringAfterLast(':')
    if (id.toLongOrNull() == null) return null
    val volume = rest.substringBeforeLast(':')
    val volumeName = volume.ifBlank { "external" }
    return "content://media/$volumeName/audio/media/$id"
}

/**
 * False only when the file is known to be gone. A permission failure stays true so restore
 * can still try, and the player reports the error instead of dropping the queue.
 */
fun uriStillPresent(context: Context, uri: String): Boolean {
    if (uri.startsWith("file:")) {
        return File(uri.removePrefix("file://")).isFile
    }
    if (!uri.startsWith("content:")) return true
    return try {
        context.contentResolver.query(Uri.parse(uri), arrayOf("_id"), null, null, null)?.use { cursor ->
            cursor.moveToFirst()
        } ?: true
    } catch (e: CancellationException) {
        throw e
    } catch (_: SecurityException) {
        true
    } catch (_: Exception) {
        true
    }
}
