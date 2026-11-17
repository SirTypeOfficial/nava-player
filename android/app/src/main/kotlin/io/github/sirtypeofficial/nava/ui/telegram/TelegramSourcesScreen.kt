// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.telegram

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.TelegramLibrarySync
import io.github.sirtypeofficial.nava.player.platform.TelegramPlaybackIndex
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.telegram.TelegramChatKind
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import kotlinx.coroutines.flow.first
import org.koin.core.context.GlobalContext

@Composable
fun TelegramSourcesRoute() {
    val koin = GlobalContext.get()
    val viewModel = viewModel {
        val settings = koin.get<SettingsRepository>()
        val sync = koin.get<TelegramLibrarySync>()
        val library = koin.get<LibraryRepository>()
        val index = koin.get<TelegramPlaybackIndex>()
        TelegramSourcesViewModel(
            loadChats = { koin.get<TelegramClient>().chats() },
            readSelected = { settings.telegramChatIds.first() },
            writeSelected = { settings.setTelegramChatIds(it) },
            syncTracks = {
                val outcomes = sync.sync()
                index.rememberAll(library.telegramFileIds())
                index.rememberLinks(library.telegramLocalLinks())
                outcomes
            },
            rememberChats = { chats, selected -> library.rememberTelegramChats(chats, selected) },
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    TelegramSourcesList(
        state = state,
        onToggle = viewModel::toggle,
        onQuery = viewModel::setQuery,
        onRetry = viewModel::refresh,
        onSyncRetry = viewModel::retry,
    )
}

@Composable
fun TelegramSourcesList(
    state: TelegramSourcesUiState,
    onToggle: (Long, Boolean) -> Unit,
    onQuery: (String) -> Unit,
    onRetry: () -> Unit,
    onSyncRetry: (Long) -> Unit,
) {
    val shown = state.rows.matchingTitle(state.query)
    Column(modifier = Modifier.padding(top = NavaSpacing.lg)) {
        Text(stringResource(R.string.telegram_sources_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.telegram_sources_body),
            modifier = Modifier.padding(top = NavaSpacing.sm),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (state.loading) {
            val loading = stringResource(R.string.telegram_sources_loading)
            CircularProgressIndicator(
                modifier = Modifier
                    .padding(top = NavaSpacing.sm)
                    .semantics { contentDescription = loading },
            )
        } else if (state.error) {
            Text(
                text = stringResource(R.string.telegram_sources_error),
                modifier = Modifier.padding(top = NavaSpacing.sm),
                style = MaterialTheme.typography.bodyLarge,
            )
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.action_retry))
            }
        } else {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = NavaSpacing.sm),
                singleLine = true,
                label = { Text(stringResource(R.string.telegram_sources_search)) },
            )
            if (shown.isEmpty()) {
                Text(
                    text = stringResource(R.string.telegram_sources_empty),
                    modifier = Modifier.padding(top = NavaSpacing.sm),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        if (!state.loading && !state.error) shown.forEach { row ->
            val title = row.title.ifBlank { stringResource(R.string.telegram_chat_untitled) }
            val toggle = stringResource(R.string.telegram_source_toggle, title)
            val toggleState = stringResource(if (row.selected) R.string.a11y_state_on else R.string.a11y_state_off)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NavaSpacing.touch),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.bodyLarge)
                    Text(text = row.kind.label(), style = MaterialTheme.typography.bodyMedium)
                    if (row.selected) SourceSyncLine(row, onSyncRetry)
                }
                Switch(
                    checked = row.selected,
                    onCheckedChange = { onToggle(row.id, it) },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.semantics {
                        contentDescription = toggle
                        stateDescription = toggleState
                    },
                )
            }
        }
    }
}

@Composable
private fun SourceSyncLine(row: TelegramSourceRow, onSyncRetry: (Long) -> Unit) {
    when (row.sync) {
        TelegramSourceSync.Idle -> Unit
        TelegramSourceSync.Syncing -> {
            val label = stringResource(R.string.telegram_source_syncing)
            Text(
                text = label,
                modifier = Modifier.semantics { contentDescription = label },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        TelegramSourceSync.Synced -> {
            val label = pluralStringResource(R.plurals.telegram_source_synced, row.songCount, row.songCount)
            Text(
                text = label,
                modifier = Modifier.semantics { contentDescription = label },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        TelegramSourceSync.Error -> {
            val label = stringResource(R.string.telegram_source_sync_error)
            val untitled = stringResource(R.string.telegram_chat_untitled)
            val retry = stringResource(R.string.telegram_source_retry, row.title.ifBlank { untitled })
            Text(
                text = label,
                modifier = Modifier.semantics { contentDescription = label },
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(
                onClick = { onSyncRetry(row.id) },
                modifier = Modifier
                    .heightIn(min = NavaSpacing.touch)
                    .semantics { contentDescription = retry },
            ) {
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

@Composable
private fun TelegramChatKind.label(): String = when (this) {
    TelegramChatKind.Private -> stringResource(R.string.telegram_chat_private)
    TelegramChatKind.Group -> stringResource(R.string.telegram_chat_group)
    TelegramChatKind.Channel -> stringResource(R.string.telegram_chat_channel)
    TelegramChatKind.Unknown -> stringResource(R.string.telegram_chat_unknown)
}
