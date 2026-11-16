// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.NavaTokens
import io.github.sirtypeofficial.nava.ui.components.GlassSurface

@Composable
fun ShellChrome(
    selected: ShellTab?,
    searchSelected: Boolean,
    onSelect: (ShellTab) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedLabel = stringResource(R.string.state_selected)
    val notSelectedLabel = stringResource(R.string.state_not_selected)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NavaTokens.Space.s8),
    ) {
        GlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(NavaTokens.Space.touch + NavaTokens.Space.s16)
                .semantics { testTag = "shell-nav-pill" },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(NavaTokens.Space.touch + NavaTokens.Space.s16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                shellTabs().forEach { tab ->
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
        ShellSearch(
            selected = searchSelected,
            stateLabel = if (searchSelected) selectedLabel else notSelectedLabel,
            onClick = onSearch,
        )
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
    val highlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    Column(
        modifier = modifier
            .fillMaxHeight()
            .defaultMinSize(minWidth = NavaTokens.Space.touch, minHeight = NavaTokens.Space.touch)
            .padding(NavaTokens.Space.s4)
            .clip(RoundedCornerShape(LocalNavaShapes.current.pill))
            .background(if (selected) highlight else Color.Transparent)
            .semantics(mergeDescendants = true) {
                testTag = "shell-tab"
                role = Role.Tab
                this.selected = selected
                stateDescription = stateLabel
            }
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = label,
            style = NavaTokens.Type.listCompact,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ShellSearch(
    selected: Boolean,
    stateLabel: String,
    onClick: () -> Unit,
) {
    val label = stringResource(R.string.nav_search)
    val highlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val shape = RoundedCornerShape(LocalNavaShapes.current.pill)
    GlassSurface(
        modifier = Modifier.size(NavaTokens.Space.touch + NavaTokens.Space.s16),
        shape = shape,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics(mergeDescendants = true) {
                    testTag = "shell-search"
                    role = Role.Button
                    this.selected = selected
                    stateDescription = stateLabel
                }
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(NavaTokens.Space.s4)
                        .background(highlight, shape),
                )
            }
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun ShellTab.icon(selected: Boolean): ImageVector = when (this) {
    ShellTab.Home -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    ShellTab.Library -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
    ShellTab.Folders -> if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
}
