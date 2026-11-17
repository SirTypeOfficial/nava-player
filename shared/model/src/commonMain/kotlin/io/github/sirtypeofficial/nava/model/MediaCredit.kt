// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

/**
 * MediaStore writes the literal `"<unknown>"` when a tag is missing.
 * Blank values and that placeholder are the same missing credit.
 * A real name is returned trimmed.
 */
fun mediaCreditOrNull(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    if (trimmed.equals("<unknown>", ignoreCase = true)) return null
    return trimmed
}
