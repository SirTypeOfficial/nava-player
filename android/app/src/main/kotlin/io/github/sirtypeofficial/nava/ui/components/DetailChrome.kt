// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.ButtonVariant
import io.github.sirtypeofficial.nava.designsystem.HeaderVariant
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.designsystem.NavaTokens
import io.github.sirtypeofficial.nava.designsystem.albumArtPalette

@Composable
fun DetailTopBar(
    title: String,
    showTitle: Boolean,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = {
            if (showTitle) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Content),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                )
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = if (showTitle) MaterialTheme.colorScheme.surface else Color.Transparent,
        ),
    )
}

@Composable
fun AccentHeader(
    accent: Color?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalNavaTokens.current
    val background = MaterialTheme.colorScheme.background
    val flat = tokens.variants.header == HeaderVariant.Flat
    val palette = albumArtPalette(
        sampled = accent,
        enabled = accent != null && !flat,
        surface = background,
        elevated = tokens.colors.elevated,
        onSurface = tokens.colors.textPrimary,
        blurFraction = 0f,
        sdkInt = 1,
    )
    val top = if (palette.accent == null) palette.headerTop else palette.headerTop.copy(alpha = 0.88f)
    CompositionLocalProvider(LocalContentColor provides palette.headerOn) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(top, background)))
                .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NavaSpacing.sm),
            content = content,
        )
    }
}

@Composable
fun RoundPlayShuffle(
    enabled: Boolean,
    playDescription: String,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalNavaTokens.current
    val stroke = tokens.variants.buttons == ButtonVariant.StrokeCircle
    val fade = if (enabled) 1f else 0.38f
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SoftCircleButton(
            description = playDescription,
            icon = Icons.Filled.PlayArrow,
            fill = tokens.colors.primary,
            tint = tokens.colors.onPrimary,
            enabled = enabled,
            fade = fade,
            stroke = stroke,
            glow = tokens.variants.glow && !stroke,
        ) { onPlay() }
        SoftCircleButton(
            description = stringResource(R.string.action_shuffle),
            icon = Icons.Filled.Shuffle,
            fill = tokens.colors.elevated,
            tint = tokens.colors.textPrimary,
            enabled = enabled,
            fade = fade,
            stroke = false,
            glow = false,
        ) { onShuffle() }
    }
}

@Composable
private fun SoftCircleButton(
    description: String,
    icon: ImageVector,
    fill: Color,
    tint: Color,
    enabled: Boolean,
    fade: Float,
    stroke: Boolean,
    glow: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalNavaTokens.current
    Box(
        modifier = Modifier
            .size(tokens.spacing.touch)
            .semantics { contentDescription = description }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (glow) {
            Box(
                Modifier
                    .size(tokens.spacing.touch)
                    .background(tokens.colors.primary.copy(alpha = 0.12f * fade), CircleShape),
            )
        }
        val glyph = if (stroke) {
            Modifier.border(NavaTokens.Glass.border, fill.copy(alpha = fade), CircleShape)
        } else {
            Modifier.background(fill.copy(alpha = fade), CircleShape)
        }
        Box(
            modifier = Modifier.size(tokens.header.playVisual).then(glyph),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint.copy(alpha = fade))
        }
    }
}
