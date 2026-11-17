// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

const val MAX_DYNAMIC_SHORTCUTS: Int = 4

data class DynamicShortcutSpec(
    val id: String,
    val label: String,
    val uri: String,
    val albumIds: List<Long>,
)

fun dynamicShortcutId(key: String): String = "pin-${shortcutToken(key)}"

fun manualShortcutId(key: String): String = "home-${shortcutToken(key)}"

/** The first four pins, in pin order. */
fun dynamicShortcutSpecs(pins: List<PinnedFolder>): List<DynamicShortcutSpec> =
    pins.take(MAX_DYNAMIC_SHORTCUTS).map { pin ->
        DynamicShortcutSpec(
            id = dynamicShortcutId(pin.key),
            label = pin.displayName.ifBlank { pin.key },
            uri = folderShortcutUri(pin.key),
            albumIds = pin.albumIds,
        )
    }

internal fun shortcutToken(key: String): String {
    var hash = 0x811c9dc5.toInt()
    for (byte in key.encodeToByteArray()) {
        hash = hash xor (byte.toInt() and 0xff)
        hash *= 0x01000193
    }
    return hash.toUInt().toString(16)
}
