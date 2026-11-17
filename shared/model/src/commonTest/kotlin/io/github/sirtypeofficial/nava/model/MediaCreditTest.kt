// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MediaCreditTest {
    @Test
    fun blankAndMediaStoreUnknownAreMissing() {
        assertNull(mediaCreditOrNull(null))
        assertNull(mediaCreditOrNull("  "))
        assertNull(mediaCreditOrNull("<unknown>"))
        assertNull(mediaCreditOrNull("<UNKNOWN>"))
        assertEquals("Unknown", mediaCreditOrNull(" Unknown "))
        assertEquals("Ada", mediaCreditOrNull("Ada"))
    }
}
