// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.style.TextOverflow
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.LocalNavaMotion
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.LocalNavaSpacing
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.designsystem.NavIndicator
import io.github.sirtypeofficial.nava.designsystem.NavaMotion
import io.github.sirtypeofficial.nava.designsystem.NavaShell
import io.github.sirtypeofficial.nava.ui.components.GlassSurface
import io.github.sirtypeofficial.nava.ui.components.navaPress

/** Indicator travel. Intensity scales it; reduce-motion and intensity 0 are instant. */
fun shellIndicatorDurationMs(motion: NavaMotion): Int = motion.durationMs(motion.shortMs)

/**
 * Bottom inset the dock must clear.
 * Reads the window values directly. [androidx.compose.foundation.layout.navigationBarsPadding]
 * is zero after the shell consumes that inset, which left the bar under the gesture handle.
 */
@Composable
fun shellGestureInset(): Dp {
    val density = LocalDensity.current
    val bars = WindowInsets.navigationBars.getBottom(density)
    val drawing = WindowInsets.safeDrawing.exclude(WindowInsets.ime).getBottom(density)
    return with(density) { maxOf(bars, drawing).toDp() }
}

/**
 * Mini player and navigation, fully above [navigationBarInset].
 * Pass [shellGestureInset] from outside any `consumeWindowInsets` padding modifier.
 */
@Composable
fun ShellDock(
    navigationBarInset: Dp,
    selected: ShellTab?,
    searchSelected: Boolean,
    onSelect: (ShellTab) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    topContent: @Composable () -> Unit = {},
) {
    val spacing = LocalNavaSpacing.current
    Column(
        modifier
            .padding(bottom = navigationBarInset)
            .padding(horizontal = spacing.sm)
            .padding(bottom = spacing.xs),
    ) {
        topContent()
        ShellChrome(
            selected = selected,
            searchSelected = searchSelected,
            onSelect = onSelect,
            onSearch = onSearch,
        )
    }
}

@Composable
fun ShellChrome(
    selected: ShellTab?,
    searchSelected: Boolean,
    onSelect: (ShellTab) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalNavaSpacing.current
    val selectedLabel = stringResource(R.string.state_selected)
    val notSelectedLabel = stringResource(R.string.state_not_selected)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(NavaShell.navBar),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        NavBar(
            selected = selected,
            selectedLabel = selectedLabel,
            notSelectedLabel = notSelectedLabel,
            onSelect = onSelect,
            modifier = Modifier.weight(1f),
        )
        ShellSearch(
            selected = searchSelected,
            stateLabel = if (searchSelected) selectedLabel else notSelectedLabel,
            onClick = onSearch,
        )
    }
}

@Composable
private fun NavBar(
    selected: ShellTab?,
    selectedLabel: String,
    notSelectedLabel: String,
    onSelect: (ShellTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shapes = LocalNavaShapes.current
    val tabs = shellTabs()
    GlassSurface(
        modifier = modifier
            .height(NavaShell.navBar)
            .semantics { testTag = "shell-nav-pill" },
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(shapes.pill),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val index = selected?.let { tabs.indexOf(it) } ?: -1
            val tabWidth = maxWidth / tabs.size
            if (index >= 0) {
                NavSelectionMark(index = index, tabWidth = tabWidth)
            }
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { tab ->
                    val on = selected == tab
                    ShellDestination(
                        label = stringResource(tab.label),
                        icon = tab.icon(on),
                        selected = on,
                        stateLabel = if (on) selectedLabel else notSelectedLabel,
                        onClick = { onSelect(tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavSelectionMark(
    index: Int,
    tabWidth: Dp,
) {
    val motion = LocalNavaMotion.current
    val shapes = LocalNavaShapes.current
    val spacing = LocalNavaSpacing.current
    val ms = shellIndicatorDurationMs(motion)
    val slide by animateDpAsState(
        targetValue = tabWidth * index,
        animationSpec = if (ms == 0) snap() else tween(ms, easing = LinearOutSlowInEasing),
        label = "nav-indicator",
    )
    val tonal = LocalNavaTokens.current.variants.navigation == NavIndicator.TonalPill
    Box(
        Modifier
            .offset(x = slide)
            .width(tabWidth)
            .fillMaxHeight()
            .semantics { invisibleToUser() },
    ) {
        if (tonal) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(NavaShell.tonalIndicator)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        RoundedCornerShape(shapes.pill),
                    ),
            )
        } else {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = spacing.xs)
                    .width(NavaShell.indicatorWidth)
                    .height(NavaShell.indicatorHeight)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(shapes.pill)),
            )
        }
    }
}

@Composable
private fun ShellDestination(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    stateLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalNavaSpacing.current
    val showLabels = LocalDensity.current.fontScale < NavaShell.LABEL_HIDE_FONT_SCALE
    val interaction = remember { MutableInteractionSource() }
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .fillMaxHeight()
            .defaultMinSize(minWidth = spacing.touch, minHeight = spacing.touch)
            .navaPress(interaction)
            .semantics(mergeDescendants = true) {
                testTag = "shell-tab"
                role = Role.Tab
                this.selected = selected
                stateDescription = stateLabel
                if (!showLabels) contentDescription = label
            }
            .clickable(interactionSource = interaction, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(NavaShell.icon),
            tint = tint,
        )
        if (showLabels) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ShellSearch(
    selected: Boolean,
    stateLabel: String,
    onClick: () -> Unit,
) {
    val label = stringResource(R.string.nav_search)
    val spacing = LocalNavaSpacing.current
    val shapes = LocalNavaShapes.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(spacing.touch)
            .navaPress(interaction)
            .semantics(mergeDescendants = true) {
                testTag = "shell-search"
                role = Role.Button
                this.selected = selected
                stateDescription = stateLabel
                contentDescription = label
            }
            .clickable(interactionSource = interaction, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(NavaShell.searchVisual)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(shapes.pill)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                modifier = Modifier.size(NavaShell.icon),
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

private fun ShellTab.icon(selected: Boolean): ImageVector = when (this) {
    ShellTab.Home -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    ShellTab.Library -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
    ShellTab.Folders -> if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
}
