// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag as semanticsTag
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing

data class GlassSortChoice(
    val id: String,
    val label: String,
)

@Composable
fun GlassSortMenu(
    options: List<GlassSortChoice>,
    selectedId: String,
    descending: Boolean,
    onSelect: (String) -> Unit,
    onToggleDirection: () -> Unit,
    showDirection: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
        IconButton(
            onClick = { open = true },
            modifier = Modifier.testTag("library_sort"),
        ) {
            Icon(Icons.Filled.Sort, contentDescription = stringResource(R.string.action_sort))
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            GlassSurface(modifier = Modifier.widthIn(min = NavaSpacing.xxl * 6)) {
                GlassSortOptions(
                    options = options,
                    selectedId = selectedId,
                    descending = descending,
                    showDirection = showDirection,
                    onSelect = { id ->
                        onSelect(id)
                        open = false
                    },
                    onToggleDirection = onToggleDirection,
                )
            }
        }
    }
}

@Composable
internal fun GlassSortOptions(
    options: List<GlassSortChoice>,
    selectedId: String,
    descending: Boolean,
    showDirection: Boolean,
    onSelect: (String) -> Unit,
    onToggleDirection: () -> Unit,
) {
    val selectedLabel = stringResource(R.string.state_selected)
    val unselectedLabel = stringResource(R.string.state_not_selected)
    val ascending = stringResource(R.string.sort_ascending)
    val descendingLabel = stringResource(R.string.sort_descending)
    Column(modifier = Modifier.padding(vertical = NavaSpacing.xs)) {
        if (showDirection) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NavaSpacing.touch)
                    .clickable(role = Role.Button, onClick = onToggleDirection)
                    .padding(horizontal = NavaSpacing.lg)
                    .testTag("sort_direction")
                    .semantics {
                        stateDescription = if (descending) descendingLabel else ascending
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (descending) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (descending) descendingLabel else ascending,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = NavaSpacing.sm),
                )
            }
        }
        options.forEach { choice ->
            val selected = choice.id == selectedId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NavaSpacing.touch)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            Color.Transparent
                        },
                    )
                    .clickable(role = Role.RadioButton, onClick = { onSelect(choice.id) })
                    .padding(horizontal = NavaSpacing.lg)
                    .semantics(mergeDescendants = true) {
                        semanticsTag = "sort_option_${choice.id}"
                        this.selected = selected
                        stateDescription = if (selected) selectedLabel else unselectedLabel
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = choice.label,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                if (selected) {
                    Spacer(Modifier.size(NavaSpacing.sm))
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
