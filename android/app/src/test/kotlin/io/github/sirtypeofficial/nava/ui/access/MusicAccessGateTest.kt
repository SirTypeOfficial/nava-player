// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.access

import org.junit.Assert.assertEquals
import org.junit.Test

class MusicAccessGateTest {
    @Test
    fun firstLaunchAsksUntilTheRequestIsHandled() {
        assertEquals(MusicAccessGate.Onboarding, musicAccessGate(granted = false, requestHandled = false))
        assertEquals(MusicAccessGate.Banner, musicAccessGate(granted = false, requestHandled = true))
        assertEquals(MusicAccessGate.Ready, musicAccessGate(granted = true, requestHandled = false))
        assertEquals(MusicAccessGate.Ready, musicAccessGate(granted = true, requestHandled = true))
    }

    @Test
    fun aGrantAfterReturningFromSettingsStartsAScan() {
        assertEquals(true, scanAfterResume(wasGranted = false, nowGranted = true))
        assertEquals(false, scanAfterResume(wasGranted = true, nowGranted = true))
        assertEquals(false, scanAfterResume(wasGranted = false, nowGranted = false))
    }
}
