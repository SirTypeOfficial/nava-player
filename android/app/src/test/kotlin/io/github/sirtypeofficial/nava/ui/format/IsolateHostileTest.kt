// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.format

import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Pre-written acceptance test for item m4. Agents must not edit this file. */
class IsolateHostileTest {
    @Test
    fun plainTextIsWrappedExactlyAsBefore() {
        assertEquals("\u2068Hi\u2069", isolate("Hi"))
        assertEquals("\u2068\u0622\u0647\u0646\u06AF\u2069", isolate("\u0622\u0647\u0646\u06AF"))
    }

    @Test
    fun unknownBucketNeverReachesTheScreen() {
        assertEquals("\u2068\u2069", isolate(UNKNOWN_CREDIT_BUCKET))
    }

    @Test
    fun controlCharactersAreRemovedBeforeWrapping() {
        assertEquals("\u2068a, b\u2069", isolate("a\u0000b"))
        assertEquals("\u2068X\u2069", isolate("\u202eX\u202c"))
        assertEquals("\u2068Tab New\u2069", isolate("Tab\tNew"))
        for (raw in listOf("\u0000", "x\u0001y", "\uD83D", "A".repeat(5000))) {
            val inner = isolate(raw).removePrefix("\u2068").removeSuffix("\u2069")
            assertFalse(inner.any { it.code < 0x20 || it.code == 0x7F || it.code in 0x80..0x9F })
            assertFalse(inner.length > 1024)
        }
    }
}
