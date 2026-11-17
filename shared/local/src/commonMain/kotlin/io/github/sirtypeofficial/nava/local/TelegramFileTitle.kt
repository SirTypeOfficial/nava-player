// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

private val LEADING_ID = Regex("""^(?:\d{6,}[\s_\-]*)+""")
private val LEADING_STAMP = Regex("""^(?:\d{4}[-_]?\d{2}[-_]?\d{2}(?:[-_]?\d{2}){0,3}[\s_\-]*)+""")
private val SPACES = Regex("""\s+""")

/** File name used when a Telegram download has no embedded title. */
fun titleFromFileName(raw: String): String {
    val base = raw.substringAfterLast('/').substringAfterLast('\\').trim()
    if (base.isEmpty()) return ""
    val dot = base.lastIndexOf('.')
    val extension = if (dot > 0) base.substring(dot + 1) else ""
    val stem = if (dot > 0 && extension.length in 1..5 && extension.none { it.isWhitespace() }) {
        base.substring(0, dot)
    } else {
        base
    }
    var text = stem.replace(LEADING_ID, "")
    text = text.replace(LEADING_STAMP, "")
    text = text.replace('_', ' ').replace(SPACES, " ").trim()
    if (text.isNotEmpty()) return text
    return stem.replace('_', ' ').replace(SPACES, " ").trim().ifBlank { base }
}
