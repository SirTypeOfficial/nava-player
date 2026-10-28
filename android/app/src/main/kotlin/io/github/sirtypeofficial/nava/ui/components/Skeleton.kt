// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaRadius
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.designsystem.lerpColor

fun skeletonShimmers(reducedMotion: Boolean): Boolean = !reducedMotion

@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    labeled: Boolean = true,
) {
    val reduced = reducedMotion()
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val peak = MaterialTheme.colorScheme.surfaceContainerHighest
    val shape = RoundedCornerShape(NavaRadius.small)
    val color = if (!skeletonShimmers(reduced)) {
        base
    } else {
        val transition = rememberInfiniteTransition(label = "skeleton")
        val fraction by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "skeleton-fraction",
        )
        lerpColor(base, peak, fraction)
    }
    val description = if (labeled) stringResource(R.string.state_loading_title) else null
    val semantics = if (description == null) {
        Modifier
    } else {
        Modifier.semantics { contentDescription = description }
    }
    Box(
        modifier
            .clip(shape)
            .then(semantics)
            .background(color, shape),
    )
}

@Composable
fun SkeletonLines(rows: Int = 6, modifier: Modifier = Modifier) {
    val loading = stringResource(R.string.state_loading_title)
    Column(
        modifier
            .padding(NavaSpacing.lg)
            .semantics { contentDescription = loading },
        verticalArrangement = Arrangement.spacedBy(NavaSpacing.md),
    ) {
        repeat(rows) {
            Skeleton(Modifier.fillMaxWidth().height(NavaSpacing.touch), labeled = false)
        }
    }
}

@Composable
fun HomeSkeleton(modifier: Modifier = Modifier) {
    val loading = stringResource(R.string.state_loading_title)
    Column(
        modifier
            .padding(NavaSpacing.lg)
            .semantics { contentDescription = loading },
        verticalArrangement = Arrangement.spacedBy(NavaSpacing.md),
    ) {
        Skeleton(Modifier.fillMaxWidth(0.55f).height(36.dp), labeled = false)
        Row(horizontalArrangement = Arrangement.spacedBy(NavaSpacing.sm)) {
            Skeleton(Modifier.weight(1f).height(NavaSpacing.touch), labeled = false)
            Skeleton(Modifier.weight(1f).height(NavaSpacing.touch), labeled = false)
        }
        Skeleton(Modifier.width(140.dp).height(24.dp), labeled = false)
        Row(horizontalArrangement = Arrangement.spacedBy(NavaSpacing.md)) {
            repeat(2) {
                Skeleton(Modifier.size(148.dp), labeled = false)
            }
        }
    }
}
