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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import org.koin.core.context.GlobalContext

@Composable
fun SettingsRoute() {
    val koin = remember { GlobalContext.get() }
    val viewModel = viewModel {
        SettingsViewModel(settings = koin.get(), repository = koin.get())
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreen(state, viewModel::setHideDuplicates)
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onHideDuplicates: (Boolean) -> Unit,
) {
    val label = stringResource(R.string.settings_hide_duplicates)
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.nav_settings)) })
        Text(
            text = stringResource(R.string.settings_library),
            modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
            style = MaterialTheme.typography.titleMedium,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = NavaSpacing.touch)
                .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(R.string.settings_hide_duplicates_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = state.hideDuplicates,
                onCheckedChange = onHideDuplicates,
                modifier = Modifier.semantics { contentDescription = label },
            )
        }
        if (state.duplicateGroups > 0) {
            Text(
                text = stringResource(R.string.settings_duplicate_groups, state.duplicateGroups),
                modifier = Modifier.padding(horizontal = NavaSpacing.lg),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
