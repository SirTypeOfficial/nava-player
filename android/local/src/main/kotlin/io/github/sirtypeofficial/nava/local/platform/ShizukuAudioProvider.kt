// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import io.github.sirtypeofficial.nava.local.pathFromShizukuPlaybackUri
import java.io.FileNotFoundException

/**
 * Read-only playback URI for a file that stays in Telegram's folder.
 * Not exported. Media3 in this process opens it; nothing is copied.
 */
class ShizukuAudioProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode.contains('w') || mode.contains('t')) throw FileNotFoundException("read-only")
        val path = pathFromShizukuPlaybackUri(uri.toString()) ?: throw FileNotFoundException("path")
        return ShizukuAudioGate.open(path) ?: throw FileNotFoundException("unavailable")
    }

    override fun getType(uri: Uri): String = "audio/*"

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
