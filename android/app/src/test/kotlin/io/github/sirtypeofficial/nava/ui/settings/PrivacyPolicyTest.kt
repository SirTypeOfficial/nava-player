// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class PrivacyPolicyTest {
    @Test
    fun urlPointsAtThePublishedPolicy() {
        assertEquals(
            "https://github.com/SirTypeOfficial/nava-player/blob/master/docs/PRIVACY.md",
            PrivacyPolicy.URL,
        )
    }
}
