// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TdlibNativeLoadTest {
    @Test
    fun missingLibraryDoesNotEscape() {
        assertFalse(tdlibNativeCallSucceeded { throw UnsatisfiedLinkError("libtdjni.so") })
    }

    @Test
    fun initializerFailureDoesNotEscape() {
        assertFalse(
            tdlibNativeCallSucceeded {
                throw ExceptionInInitializerError(UnsatisfiedLinkError("libtdjni.so"))
            },
        )
    }

    @Test
    fun classMissingAfterFailedInitDoesNotEscape() {
        assertFalse(tdlibNativeCallSucceeded { throw NoClassDefFoundError("org.drinkless.tdlib.Client") })
    }

    @Test
    fun successfulProbeStaysAvailable() {
        assertTrue(tdlibNativeCallSucceeded { })
    }

    @Test
    fun otherFailuresStillSurface() {
        try {
            tdlibNativeCallSucceeded { throw IllegalStateException("boom") }
            error("expected IllegalStateException")
        } catch (error: IllegalStateException) {
            assertEquals("boom", error.message)
        }
    }
}
