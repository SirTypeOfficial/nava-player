// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

/**
 * Opens the system media output switcher. androidx.mediarouter is not on the classpath,
 * so this uses the platform settings panel and falls back to Bluetooth settings.
 */
fun Context.openAudioOutput() {
    val primary = Intent(audioOutputAction(Build.VERSION.SDK_INT)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val launch = if (primary.resolveActivity(packageManager) != null) {
        primary
    } else {
        Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { startActivity(launch) }
}

fun Context.shareLocalTrack(mediaStoreId: Long?, documentUri: String?) {
    shareTrack(mediaStoreId, documentUri, filePath = null)
}

fun Context.shareTrack(mediaStoreId: Long?, documentUri: String?, filePath: String?) {
    val uri = localTrackUri(mediaStoreId, documentUri) ?: fileProviderUri(this, filePath) ?: return
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "audio/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun fileProviderUri(context: Context, filePath: String?): Uri? {
    val path = filePath?.trim().orEmpty()
    if (!path.startsWith("/")) return null
    val file = File(path)
    if (!file.isFile) return null
    return runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }.getOrNull()
}

private fun localTrackUri(mediaStoreId: Long?, documentUri: String?): Uri? = when {
    mediaStoreId != null && mediaStoreId != 0L ->
        ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaStoreId)
    !documentUri.isNullOrBlank() -> Uri.parse(documentUri)
    else -> null
}
