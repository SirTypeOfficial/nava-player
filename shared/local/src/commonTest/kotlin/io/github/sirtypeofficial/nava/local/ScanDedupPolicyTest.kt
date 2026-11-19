// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * Pre-written acceptance test for item p4 (0.8.4): an unchanged rescan must not rebuild every duplicate cluster,
 * and the change key covers audio rows only (a new screenshot must not force a full music rescan). Agents must not edit.
 */
class ScanDedupPolicyTest {
    @Test
    fun unchangedScanSkipsTheDuplicateRebuild() {
        assertFalse(shouldRebuildDuplicates(forced = false, upserted = 0, removed = 0, enriched = 0, dropped = 0))
    }

    @Test
    fun anyChangeOrAUserRefreshRebuilds() {
        assertTrue(shouldRebuildDuplicates(forced = true, upserted = 0, removed = 0, enriched = 0, dropped = 0))
        assertTrue(shouldRebuildDuplicates(forced = false, upserted = 1, removed = 0, enriched = 0, dropped = 0))
        assertTrue(shouldRebuildDuplicates(forced = false, upserted = 0, removed = 2, enriched = 0, dropped = 0))
        assertTrue(shouldRebuildDuplicates(forced = false, upserted = 0, removed = 0, enriched = 3, dropped = 0))
        assertTrue(shouldRebuildDuplicates(forced = false, upserted = 0, removed = 0, enriched = 0, dropped = 1))
    }

    @Test
    fun audioKeyChangesWithCountOrNewestGeneration() {
        assertEquals("audio:120:5512", audioGenerationKey(120, 5512L))
        assertNotEquals(audioGenerationKey(120, 5512L), audioGenerationKey(121, 5512L))
        assertNotEquals(audioGenerationKey(120, 5512L), audioGenerationKey(120, 5513L))
        assertEquals("audio:0:0", audioGenerationKey(-4, -9L))
    }
}
