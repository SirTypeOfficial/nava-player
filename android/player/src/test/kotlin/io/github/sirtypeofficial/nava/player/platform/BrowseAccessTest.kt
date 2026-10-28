// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowseAccessTest {
    @Test
    fun ownerBrowserAndStrangers() {
        assertEquals(MediaAccess.Owner, mediaCallerAllowed("app", "app", 12_345))
        assertEquals(
            MediaAccess.Browser,
            mediaCallerAllowed("app", "com.google.android.projection.gearhead", 222),
        )
        assertEquals(MediaAccess.Browser, mediaCallerAllowed("app", "com.android.bluetooth", 50))
        assertEquals(MediaAccess.Browser, mediaCallerAllowed("app", "com.oem.media", ANDROID_SYSTEM_UID))
        assertEquals(MediaAccess.Browser, mediaCallerAllowed("app", "com.oem.bt", ANDROID_BLUETOOTH_UID))
        assertEquals(MediaAccess.Denied, mediaCallerAllowed("app", "com.example.other", 14_000))
    }
}
