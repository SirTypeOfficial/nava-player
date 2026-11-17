// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import kotlin.test.Test
import kotlin.test.assertEquals

class DynamicShortcutTest {
    @Test
    fun keepsPinOrderAndCapsAtFour() {
        val pins = (1..5).map { index ->
            PinnedFolder(
                key = "folder-$index",
                kind = PinnedFolderKind.Local,
                displayName = "Name $index",
                position = index - 1,
                pinnedAtMs = index.toLong(),
            )
        }
        val specs = dynamicShortcutSpecs(pins)
        assertEquals(MAX_DYNAMIC_SHORTCUTS, specs.size)
        assertEquals(listOf("Name 1", "Name 2", "Name 3", "Name 4"), specs.map { it.label })
        assertEquals(pins.take(4).map { folderShortcutUri(it.key) }, specs.map { it.uri })
        val reversed = dynamicShortcutSpecs(pins.asReversed())
        assertEquals(listOf("Name 5", "Name 4", "Name 3", "Name 2"), reversed.map { it.label })
    }
}
