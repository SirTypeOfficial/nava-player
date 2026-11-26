// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
    val small = 8.dp
    val medium = 12.dp
}

val LocalNavaSpacing = staticCompositionLocalOf {
    navaSpacing(NavaDesignStyle.ImmersiveAudio, NavaDensity.Comfortable)
}
val LocalNavaRadius = staticCompositionLocalOf { NavaRadius }

@Composable
fun NavaTheme(
    settings: ThemeSettings = ThemeSettings(),
    dynamicScheme: ColorScheme? = null,
    dynamicColorAvailable: Boolean = dynamicScheme != null,
    content: @Composable () -> Unit,
) {
    val resolved = resolveTheme(
        settings = settings,
        dynamicColorAvailable = dynamicColorAvailable && dynamicScheme != null,
        systemInDarkTheme = isSystemInDarkTheme(),
    )
    val dynamic = if (resolved.useDynamic) dynamicScheme else null
    val tokens = resolveNavaTokens(
        settings = settings.copy(amoled = resolved.amoled, accent = resolved.accent),
        dark = resolved.dark,
        dynamic = dynamic,
    )
    val scheme = buildColorScheme(
        style = resolved.style,
        dark = resolved.dark,
        amoled = resolved.amoled,
        accent = resolved.accent,
        dynamic = dynamic,
    )
    CompositionLocalProvider(
        LocalNavaTokens provides tokens,
        LocalNavaSpacing provides tokens.spacing,
        LocalNavaRadius provides NavaRadius,
        LocalNavaShapes provides tokens.shapes,
        LocalNavaGlass provides navaGlass(settings.glassIntensity, resolved.style),
        LocalNavaMotion provides tokens.motion,
    ) {
        MaterialTheme(colorScheme = scheme, typography = navaTypography(tokens.type)) {
            CompositionLocalProvider(LocalRippleConfiguration provides navaRipple(scheme.primary)) {
                Surface(modifier = Modifier.fillMaxSize(), color = scheme.background) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        content()
                    }
                }
            }
        }
    }
}

fun navaRipple(color: androidx.compose.ui.graphics.Color): RippleConfiguration = RippleConfiguration(
    color = color,
    rippleAlpha = RippleAlpha(
        pressedAlpha = NavaRipple.pressed,
        focusedAlpha = NavaRipple.focused,
        draggedAlpha = NavaRipple.dragged,
        hoveredAlpha = NavaRipple.hovered,
    ),
)

fun navaTypography(type: NavaTypeTokens = NavaTypeTokens(
    display = NavaTypeScale.display,
    headline = NavaTypeScale.headline,
    title = NavaTypeScale.title,
    titleCompact = NavaTypeScale.titleCompact,
    body = NavaTypeScale.body,
    bodyCompact = NavaTypeScale.bodyCompact,
    label = NavaTypeScale.label,
)): Typography = Typography(
    displayLarge = type.display,
    displayMedium = type.headline,
    displaySmall = type.headline,
    headlineLarge = type.display,
    headlineMedium = type.headline,
    headlineSmall = type.headline,
    titleLarge = type.title,
    titleMedium = type.titleCompact,
    titleSmall = type.titleCompact,
    bodyLarge = type.body,
    bodyMedium = type.bodyCompact,
    bodySmall = type.bodyCompact,
    labelLarge = type.bodyCompact.copy(fontWeight = FontWeight.Medium),
    labelMedium = type.label,
    labelSmall = type.label,
)
