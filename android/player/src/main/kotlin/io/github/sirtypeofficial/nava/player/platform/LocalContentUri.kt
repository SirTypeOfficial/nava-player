// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyId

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
