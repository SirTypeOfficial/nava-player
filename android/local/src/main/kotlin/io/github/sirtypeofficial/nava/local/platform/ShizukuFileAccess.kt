// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.os.DeadObjectException
import android.os.ParcelFileDescriptor
import io.github.sirtypeofficial.nava.local.isAllowedTelegramDataPath

/**
 * Opens a Telegram download only when the shell bridge is alive and the canonical path
 * stays inside the official private folders. A dead binder returns null.
 */
internal fun openTelegramDownload(
    path: String,
    alive: Boolean,
    canonical: (String) -> String,
    openAllowed: (String) -> ParcelFileDescriptor,
): ParcelFileDescriptor? {
    if (!alive) return null
    val resolved = runCatching { canonical(path) }.getOrNull() ?: return null
    if (!isAllowedTelegramDataPath(resolved)) return null
    return try {
        openAllowed(resolved)
    } catch (_: DeadObjectException) {
        null
    } catch (_: SecurityException) {
        null
    }
}
