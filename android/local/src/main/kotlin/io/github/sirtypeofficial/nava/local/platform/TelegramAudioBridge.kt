// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.os.ParcelFileDescriptor
import io.github.sirtypeofficial.nava.local.AudioCandidateRecord

/** The shell-side listing and the in-process fake used by tests share this. */
interface TelegramAudioBridge {
    val alive: Boolean

    fun list(roots: List<String>, sinceMillis: Long, offset: Int, limit: Int): List<AudioCandidateRecord>

    fun open(path: String): ParcelFileDescriptor
}
