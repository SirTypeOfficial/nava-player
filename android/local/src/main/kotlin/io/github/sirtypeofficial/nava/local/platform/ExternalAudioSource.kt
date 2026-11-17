// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.os.ParcelFileDescriptor
import io.github.sirtypeofficial.nava.local.FileEntry

/**
 * A readable tree of audio that is already on the device.
 * SAF implements this. ShizukuTelegramSource implements it for Telegram's private folders.
 */
interface ExternalAudioSource {
    val sourceId: String

    fun listFiles(sinceEpochMs: Long): Sequence<FileEntry>

    fun open(entry: FileEntry): ParcelFileDescriptor
}
