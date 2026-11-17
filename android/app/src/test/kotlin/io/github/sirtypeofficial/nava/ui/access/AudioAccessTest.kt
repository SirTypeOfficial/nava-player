// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.access

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioAccessTest {
    @Test
    fun firstLaunchIsDeniedUntilARequestAndASettingsGrantResumesTheScan() {
        assertEquals(AudioAccess.Granted, audioAccess(granted = true, hasRequested = false, shouldShowRationale = false))
        assertEquals(AudioAccess.Denied, audioAccess(granted = false, hasRequested = false, shouldShowRationale = false))
        assertEquals(AudioAccess.Denied, audioAccess(granted = false, hasRequested = true, shouldShowRationale = true))
        assertEquals(
            AudioAccess.PermanentlyDenied,
            audioAccess(granted = false, hasRequested = true, shouldShowRationale = false),
        )
        assertFalse(scanAfterResume(wasGranted = true, nowGranted = true))
        assertFalse(scanAfterResume(wasGranted = false, nowGranted = false))
        assertTrue(scanAfterResume(wasGranted = false, nowGranted = true))
    }
}
