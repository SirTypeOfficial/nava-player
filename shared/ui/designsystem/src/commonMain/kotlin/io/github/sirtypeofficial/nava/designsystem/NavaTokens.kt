// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Visual tokens for the floating shell. [NavaSpacing] and [NavaRadius] stay for older screens.
 */
object NavaTokens {
    object Radius {
        val pill = 999.dp
        val card = 20.dp
        val artwork = 16.dp
        val artworkSmall = 12.dp
        val sheet = 28.dp
    }

    object Space {
        val s4 = 4.dp
        val s8 = 8.dp
        val s12 = 12.dp
        val s16 = 16.dp
        val s20 = 20.dp
        val s24 = 24.dp
        val s32 = 32.dp
        val touch = 48.dp
    }

    object Glass {
        const val surfaceAlpha = 0.70f
        const val gradientTopAlpha = 0.78f
        const val gradientBottomAlpha = 0.62f
        const val borderAlpha = 0.10f
        val border = 1.dp
        val blur = 16.dp
    }

    object Elevation {
        val floating = 8.dp
    }

    object Type {
        val screenTitle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp)
        val sectionTitle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp)
        val list = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp)
        val listCompact = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp)
    }
}
