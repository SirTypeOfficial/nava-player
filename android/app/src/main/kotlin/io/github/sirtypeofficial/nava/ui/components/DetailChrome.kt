// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.HeaderVariant
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.designsystem.albumArtPalette

@Composable
fun detailTitleVisible(listState: LazyListState, listShowing: Boolean): Boolean {
    val collapsed by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 48
        }
    }
    return !listShowing || collapsed
}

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
    val fade = if (enabled) 1f else 0.38f
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onPlay,
            enabled = enabled,
            modifier = Modifier
                .size(56.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = fade), CircleShape),
        ) {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = playDescription,
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
        IconButton(
            onClick = onShuffle,
            enabled = enabled,
            modifier = Modifier
                .size(NavaSpacing.touch)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = fade), CircleShape),
        ) {
            Icon(
                Icons.Filled.Shuffle,
                contentDescription = stringResource(R.string.action_shuffle),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
