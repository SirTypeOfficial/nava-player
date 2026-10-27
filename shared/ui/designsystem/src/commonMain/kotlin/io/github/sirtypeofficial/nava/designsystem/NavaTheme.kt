// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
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

val LocalNavaSpacing = staticCompositionLocalOf { NavaSpacing }
val LocalNavaRadius = staticCompositionLocalOf { NavaRadius }

@Composable
fun NavaTheme(
    settings: ThemeSettings = ThemeSettings(),
    dynamicScheme: ColorScheme? = null,
    content: @Composable () -> Unit,
) {
    val dark = when (settings.mode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }
    val scheme = buildColorScheme(settings.source, dark, settings.amoled, dynamicScheme)
    CompositionLocalProvider(
        LocalNavaSpacing provides NavaSpacing,
        LocalNavaRadius provides NavaRadius,
    ) {
        MaterialTheme(colorScheme = scheme) {
            Surface(modifier = Modifier.fillMaxSize(), color = scheme.background) {
                Box(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
    }
}
