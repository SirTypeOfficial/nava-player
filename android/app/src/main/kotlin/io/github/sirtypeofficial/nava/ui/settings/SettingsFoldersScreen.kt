// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import io.github.sirtypeofficial.nava.library.HIDDEN_KIND_FOLDER
import io.github.sirtypeofficial.nava.library.HiddenItem
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing

@Composable
internal fun MusicFoldersScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onGrantTelegram: () -> Unit,
    onAddFolder: () -> Unit,
    onCycle: (String, FolderInclusion) -> Unit,
    hidden: List<HiddenItem> = emptyList(),
    onUnhide: (HiddenItem) -> Unit = {},
    onUnhideAll: () -> Unit = {},
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(FolderListFilter.All) }
    var confirmUnhideAll by remember { mutableStateOf(false) }
    val internal = stringResource(R.string.settings_internal_storage)
    val merged = remember(state.knownFolders, state.libraryScan) {
        mergeKnownFolders(
            state.knownFolders,
            state.libraryScan.includeFolders + state.libraryScan.excludeFolders,
        )
    }
    val described = remember(merged, internal) {
        merged.map { folder ->
            val short = shortenFolderPath(folder.path)
            FolderLine(
                folder = folder,
                name = folderDisplayName(short, internal),
                parent = collapseParentSegments(
                    short.parents,
                    if (short.rootedAtInternalStorage) internal else null,
                ),
            )
        }
    }
    val inclusions = remember(described, state.libraryScan) {
        described.map { line ->
            inclusionOf(line.folder.path, state.libraryScan.includeFolders, state.libraryScan.excludeFolders)
        }
    }
    val counts = remember(inclusions) { countFolders(inclusions) }
    val visible = remember(described, inclusions, filter, query) {
        described.zip(inclusions).filter { (line, inclusion) ->
            folderMatches(inclusion, filter, query, line.name, line.folder.path)
        }
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_music_folders)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddFolder,
                icon = {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = null)
                },
                text = { Text(stringResource(R.string.settings_add_folder)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize(),
        ) {
            if (state.scanning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
            ) {
                Column(modifier = Modifier.padding(NavaSpacing.lg)) {
                    Text(
                        text = stringResource(R.string.settings_find_telegram_downloads),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.settings_find_telegram_downloads_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = NavaSpacing.xs),
                    )
                    TextButton(
                        onClick = onGrantTelegram,
                        modifier = Modifier.heightIn(min = NavaSpacing.touch),
                    ) {
                        Text(stringResource(R.string.settings_grant_telegram_folder))
                    }
                }
            }
            Text(
                text = stringResource(R.string.settings_folders_rule),
                modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
                singleLine = true,
                label = { Text(stringResource(R.string.settings_folders_search)) },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FolderFilterChip(
                    selected = filter == FolderListFilter.All,
                    label = stringResource(R.string.settings_folders_all, counts.all),
                    onClick = { filter = FolderListFilter.All },
                )
                FolderFilterChip(
                    selected = filter == FolderListFilter.Included,
                    label = stringResource(R.string.settings_folders_included_count, counts.included),
                    onClick = { filter = FolderListFilter.Included },
                )
                FolderFilterChip(
                    selected = filter == FolderListFilter.Excluded,
                    label = stringResource(R.string.settings_folders_excluded_count, counts.excluded),
                    onClick = { filter = FolderListFilter.Excluded },
                )
            }
            if (visible.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_folders_empty),
                    modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.md),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 88.dp),
            ) {
                items(
                    items = visible,
                    key = { it.first.folder.path },
                    contentType = { _ -> "folder" },
                ) { (line, inclusion) ->
                    FolderMusicRow(
                        name = line.name,
                        parent = line.parent,
                        songCount = line.folder.songCount,
                        inclusion = inclusion,
                        onCycle = { onCycle(line.folder.path, inclusion) },
                    )
                }
                item(key = "hidden-title", contentType = "hidden-title") {
                    Text(
                        text = stringResource(R.string.hidden_items_title),
                        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.md),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                if (hidden.isEmpty()) {
                    item(key = "hidden-empty", contentType = "hidden-empty") {
                        Text(
                            text = stringResource(R.string.hidden_items_empty),
                            modifier = Modifier.padding(horizontal = NavaSpacing.lg),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    item(key = "hidden-all", contentType = "hidden-all") {
                        TextButton(
                            onClick = { confirmUnhideAll = true },
                            modifier = Modifier
                                .padding(horizontal = NavaSpacing.sm)
                                .heightIn(min = NavaSpacing.touch),
                        ) {
                            Text(stringResource(R.string.action_unhide_all))
                        }
                    }
                    items(hidden, key = { "${it.kind}:${it.key}" }, contentType = { "hidden" }) { item ->
                        HiddenItemRow(item, onUnhide = { onUnhide(item) })
                    }
                }
            }
        }
    }
    if (confirmUnhideAll) {
        AlertDialog(
            onDismissRequest = { confirmUnhideAll = false },
            title = { Text(stringResource(R.string.hidden_unhide_all_title)) },
            text = { Text(stringResource(R.string.hidden_unhide_all_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmUnhideAll = false
                    onUnhideAll()
                }) { Text(stringResource(R.string.action_unhide_all)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmUnhideAll = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun HiddenItemRow(item: HiddenItem, onUnhide: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .padding(horizontal = NavaSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    if (item.kind == HIDDEN_KIND_FOLDER) R.string.hidden_kind_folder else R.string.hidden_kind_song,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(
            onClick = onUnhide,
            modifier = Modifier.heightIn(min = NavaSpacing.touch),
        ) {
            Text(stringResource(R.string.action_unhide))
        }
    }
}

@Composable
private fun FolderFilterChip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = Modifier
            .padding(end = NavaSpacing.sm)
            .heightIn(min = NavaSpacing.touch),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

@Composable
private fun FolderMusicRow(
    name: String,
    parent: String,
    songCount: Int,
    inclusion: FolderInclusion,
    onCycle: () -> Unit,
) {
    val label = stringResource(inclusion.label())
    val description = stringResource(R.string.settings_folder_state_cd, name, label)
    val songs = stringResource(R.string.settings_folder_songs, songCount)
    val support = if (parent.isEmpty()) {
        songs
    } else {
        stringResource(R.string.settings_folder_line, parent, songs)
    }
    val dim = if (inclusion == FolderInclusion.Excluded) 0.5f else 1f
    val chipColors = if (inclusion == FolderInclusion.Excluded) {
        FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            selectedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = NavaSpacing.sm)
                .alpha(dim),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = support,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FilterChip(
            selected = inclusion != FolderInclusion.Default,
            onClick = onCycle,
            label = { Text(label) },
            colors = chipColors,
            modifier = Modifier
                .heightIn(min = NavaSpacing.touch)
                .semantics { contentDescription = description },
        )
    }
}

private fun FolderInclusion.label(): Int = when (this) {
    FolderInclusion.Default -> R.string.settings_folder_default
    FolderInclusion.Included -> R.string.settings_folder_included
    FolderInclusion.Excluded -> R.string.settings_folder_excluded
}

private data class FolderLine(
    val folder: KnownFolder,
    val name: String,
    val parent: String,
)
