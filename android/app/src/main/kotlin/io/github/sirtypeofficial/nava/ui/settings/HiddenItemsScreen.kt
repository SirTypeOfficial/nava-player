// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.library.HIDDEN_KIND_FOLDER
import io.github.sirtypeofficial.nava.library.HiddenItem
import io.github.sirtypeofficial.nava.library.LibraryRepository
import org.koin.core.context.GlobalContext

const val HIDDEN_ITEMS_ROUTE: String = "settings/hidden"

@Composable
fun HiddenItemsRoute(onBack: () -> Unit) {
    val koin = remember { GlobalContext.get() }
    val model = viewModel {
        HiddenItemsViewModel(koin.get<LibraryRepository>())
    }
    val items by model.items.collectAsStateWithLifecycle()
    HiddenItemsScreen(
        items = items,
        onBack = onBack,
        onUnhide = model::unhide,
        onUnhideAll = model::unhideAll,
    )
}

@Composable
internal fun HiddenItemsScreen(
    items: List<HiddenItem>,
    onBack: () -> Unit,
    onUnhide: (HiddenItem) -> Unit,
    onUnhideAll: () -> Unit,
) {
    var confirmUnhideAll by remember { mutableStateOf(false) }
    val labels = hiddenItemLabels(items)
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.hidden_items_title)) },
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
    ) { inner ->
        if (items.isEmpty()) {
            Text(
                text = stringResource(R.string.hidden_items_empty),
                modifier = Modifier
                    .padding(inner)
                    .padding(NavaSpacing.lg),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(inner)
                    .fillMaxSize(),
            ) {
                item(key = "unhide-all", contentType = "unhide-all") {
                    TextButton(
                        onClick = { confirmUnhideAll = true },
                        modifier = Modifier
                            .padding(horizontal = NavaSpacing.sm)
                            .heightIn(min = NavaSpacing.touch),
                    ) {
                        Text(stringResource(R.string.action_unhide_all))
                    }
                }
                items(
                    items = items.zip(labels),
                    key = { (item, _) -> "${item.kind}:${item.key}" },
                    contentType = { "hidden" },
                ) { (item, label) ->
                    HiddenItemRow(
                        label = label,
                        kind = item.kind,
                        onUnhide = { onUnhide(item) },
                    )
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
private fun HiddenItemRow(label: String, kind: String, onUnhide: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .padding(horizontal = NavaSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    if (kind == HIDDEN_KIND_FOLDER) R.string.hidden_kind_folder else R.string.hidden_kind_song,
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
