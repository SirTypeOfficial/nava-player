// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag as semanticsTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.library.ListSort
import io.github.sirtypeofficial.nava.library.ListSortField

@Composable
fun SortSheetButton(
    sort: ListSort,
    onSort: (ListSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    IconButton(
        onClick = { open = true },
        modifier = modifier.testTag("library_sort"),
    ) {
        Icon(Icons.Filled.Sort, contentDescription = stringResource(R.string.action_sort))
    }
    if (open) {
        SortSheet(
            sort = sort,
            onDismiss = { open = false },
            onField = { field ->
                onSort(sort.copy(field = field))
                open = false
            },
            onDescending = { descending -> onSort(sort.copy(descending = descending)) },
        )
    }
}

@Composable
fun SortSheet(
    sort: ListSort,
    onDismiss: () -> Unit,
    onField: (ListSortField) -> Unit,
    onDescending: (Boolean) -> Unit,
) {
    val tokens = LocalNavaTokens.current
    val shape = RoundedCornerShape(topStart = tokens.shapes.large, topEnd = tokens.shapes.large)
    val body = @Composable { SortSheetBody(sort, onDismiss, onField, onDescending) }
    if (reducedMotion()) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(tokens.colors.scrim)
                        .clickable(onClick = onDismiss),
                )
                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                    color = tokens.colors.elevated,
                    shape = shape,
                ) { body() }
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = tokens.colors.elevated,
            scrimColor = tokens.colors.scrim,
            shape = shape,
            tonalElevation = 0.dp,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) { body() }
    }
}

@Composable
private fun SortSheetBody(
    sort: ListSort,
    onDismiss: () -> Unit,
    onField: (ListSortField) -> Unit,
    onDescending: (Boolean) -> Unit,
) {
    val tokens = LocalNavaTokens.current
    val selectedLabel = stringResource(R.string.state_selected)
    val unselectedLabel = stringResource(R.string.state_not_selected)
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .testTag("sort_sheet")
            .padding(bottom = tokens.spacing.lg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = tokens.spacing.lg, end = tokens.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.action_sort),
                modifier = Modifier.weight(1f),
                style = tokens.type.title,
                color = tokens.colors.textPrimary,
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("sort_close"),
            ) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close))
            }
        }
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.spacing.lg, vertical = tokens.spacing.sm)
                .heightIn(min = tokens.spacing.touch),
        ) {
            SegmentedButton(
                selected = !sort.descending,
                onClick = { onDescending(false) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.heightIn(min = tokens.spacing.touch),
            ) {
                Text(stringResource(R.string.sort_ascending))
            }
            SegmentedButton(
                selected = sort.descending,
                onClick = { onDescending(true) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.heightIn(min = tokens.spacing.touch),
            ) {
                Text(stringResource(R.string.sort_descending))
            }
        }
        ListSortField.entries.forEach { field ->
            val selected = field == sort.field
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = tokens.spacing.touch)
                    .clickable(role = Role.RadioButton, onClick = { onField(field) })
                    .padding(horizontal = tokens.spacing.lg)
                    .semantics(mergeDescendants = true) {
                        semanticsTag = "sort_option_${field.name}"
                        this.selected = selected
                        stateDescription = if (selected) selectedLabel else unselectedLabel
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(field.labelRes()),
                    modifier = Modifier.weight(1f),
                    style = tokens.type.body,
                    color = tokens.colors.textPrimary,
                )
                if (selected) {
                    Spacer(Modifier.width(tokens.spacing.lg))
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = tokens.colors.primary,
                    )
                }
            }
        }
    }
}

@StringRes
fun ListSortField.labelRes(): Int = when (this) {
    ListSortField.Title -> R.string.sort_title
    ListSortField.Artist -> R.string.sort_artist
    ListSortField.Album -> R.string.sort_album
    ListSortField.DateAdded -> R.string.sort_date_added
    ListSortField.PlayCount -> R.string.sort_play_count
    ListSortField.Duration -> R.string.sort_duration
    ListSortField.LastPlayed -> R.string.sort_last_played
    ListSortField.FileName -> R.string.sort_file_name
    ListSortField.Folder -> R.string.sort_folder
}
