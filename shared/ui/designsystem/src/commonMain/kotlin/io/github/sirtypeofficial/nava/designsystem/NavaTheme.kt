// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object NavaSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val touch = 48.dp
}

object NavaRadius {
    val small = 8.dp
    val medium = 12.dp
}

val LocalNavaSpacing = staticCompositionLocalOf { NavaSpacing }
val LocalNavaRadius = staticCompositionLocalOf { NavaRadius }

@Composable
fun NavaTheme(
    settings: ThemeSettings = ThemeSettings(),
    dynamicScheme: ColorScheme? = null,
    dynamicColorAvailable: Boolean = dynamicScheme != null,
    rememberedPresetId: String = ThemePreset.Nava.id,
    content: @Composable () -> Unit,
) {
    val resolved = resolveTheme(
        settings = settings,
        dynamicColorAvailable = dynamicColorAvailable,
        systemInDarkTheme = isSystemInDarkTheme(),
        rememberedPresetId = rememberedPresetId,
    )
    val scheme = buildColorScheme(resolved.source, resolved.dark, resolved.amoled, dynamicScheme)
    CompositionLocalProvider(
        LocalNavaSpacing provides NavaSpacing,
        LocalNavaRadius provides NavaRadius,
        LocalNavaShapes provides navaShapes(settings.cornerScale),
        LocalNavaGlass provides navaGlass(settings.glassIntensity),
        LocalNavaMotion provides NavaMotion(reduceMotion = settings.reduceMotion),
    ) {
        MaterialTheme(colorScheme = scheme, typography = NavaTypography) {
            Surface(modifier = Modifier.fillMaxSize(), color = scheme.background) {
                Box(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
    }
}

private val NavaTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Black, fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
)
