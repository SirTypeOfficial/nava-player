// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.format

import io.github.sirtypeofficial.nava.model.MetadataSanitizer
import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET
import java.util.Locale

internal fun isolate(text: String): String {
    val shown = if (text == UNKNOWN_CREDIT_BUCKET) "" else MetadataSanitizer.text(text, maxChars = 1024)
    return "\u2068$shown\u2069"
}

internal fun formatClock(positionMs: Long): String {
    val totalSeconds = positionMs.coerceAtLeast(0) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val clock = if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
    return "\u2066$clock\u2069"
}

internal fun formatRemainingClock(remainingMs: Long): String {
    val clock = formatClock(remainingMs).removePrefix("\u2066").removeSuffix("\u2069")
    return "\u2066−$clock\u2069"
}
