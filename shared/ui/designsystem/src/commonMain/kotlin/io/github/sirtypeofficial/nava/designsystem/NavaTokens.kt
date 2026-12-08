// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Static primitives for screens that have not moved to [LocalNavaTokens] yet.
 * The resolved set for the active style is [resolveNavaTokens].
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
        val display = NavaTypeScale.display
        val screenTitle = NavaTypeScale.title
        val sectionTitle = NavaTypeScale.headline
        val list = NavaTypeScale.body
        val listCompact = NavaTypeScale.bodyCompact
        val label = NavaTypeScale.label
    }
}

object NavaTypeScale {
    val display = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp)
    val headline = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp)
    val title = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp)
    val titleCompact = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp)
    val body = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp)
    val bodyCompact = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp)
    val label = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
}
