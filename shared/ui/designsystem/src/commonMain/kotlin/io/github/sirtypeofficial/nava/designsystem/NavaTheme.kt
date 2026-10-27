// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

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
    val medium = 12.dp
}

// Ink light/dark only. Presets, dynamic color, and AMOLED arrive with the theme ticket.
private val NavaLightColors = lightColorScheme(
    primary = Color(0xFF1B3A4B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E5F0),
    onPrimaryContainer = Color(0xFF0B1E29),
    secondary = Color(0xFF5C5346),
    background = Color(0xFFF7F5F2),
    surface = Color(0xFFF7F5F2),
    onBackground = Color(0xFF1A1C1E),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFE4E2DE),
    onSurfaceVariant = Color(0xFF44474C),
    outline = Color(0xFF74777D),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
)

private val NavaDarkColors = darkColorScheme(
    primary = Color(0xFF9ECAE1),
    onPrimary = Color(0xFF003248),
    primaryContainer = Color(0xFF1B3A4B),
    onPrimaryContainer = Color(0xFFD3E5F0),
    secondary = Color(0xFFD4C4B0),
    background = Color(0xFF121416),
    surface = Color(0xFF121416),
    onBackground = Color(0xFFE2E2E6),
    onSurface = Color(0xFFE2E2E6),
    surfaceVariant = Color(0xFF333538),
    onSurfaceVariant = Color(0xFFC4C6CD),
    outline = Color(0xFF8E9099),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

@Composable
fun NavaTheme(content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme()) NavaDarkColors else NavaLightColors
    MaterialTheme(colorScheme = scheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = scheme.background) {
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}
