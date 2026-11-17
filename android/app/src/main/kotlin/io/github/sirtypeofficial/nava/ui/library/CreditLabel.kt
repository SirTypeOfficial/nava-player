// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET

internal fun creditLabel(raw: String?, bucket: String, blank: String): String {
    val value = raw?.trim().orEmpty()
    if (value == UNKNOWN_CREDIT_BUCKET) return bucket
    if (value.isEmpty()) return blank
    return value
}
