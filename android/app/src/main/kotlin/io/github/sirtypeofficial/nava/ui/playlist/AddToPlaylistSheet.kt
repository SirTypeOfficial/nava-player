// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.ui.components.TrackRow
import io.github.sirtypeofficial.nava.ui.components.navaItemPlacement
import io.github.sirtypeofficial.nava.ui.format.isolate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionsHost(
    viewModel: SongActionsViewModel,
    snackbar: SnackbarHostState,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val added = stringResource(R.string.snackbar_added_to_playlist)
    val already = stringResource(R.string.snackbar_already_in_playlist)
    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        val message = when (notice) {
            is SongNotice.Added -> if (notice.count > 0) added else already
        }
        snackbar.showSnackbar(message)
        viewModel.consumeNotice()
    }
    if (state.pendingCopyId != null) {
        ModalBottomSheet(onDismissRequest = viewModel::dismiss) {
            Text(
                text = stringResource(R.string.action_add_to_playlist),
                modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
                style = MaterialTheme.typography.titleMedium,
            )
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)) {
                items(state.playlists, key = { it.id.value }, contentType = { "playlist" }) { playlist ->
                    TrackRow(
                        modifier = navaItemPlacement(),
                        title = isolate(playlist.name),
                        artist = "",
                        durationMs = null,
                        onClick = { viewModel.add(playlist.id.value) },
                    )
                }
                item(key = "new", contentType = "new") {
                    TextButton(
                        onClick = viewModel::beginCreate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = NavaSpacing.touch),
                    ) { Text(stringResource(R.string.action_new_playlist)) }
                }
            }
        }
    }
    if (state.creating) {
        PlaylistNameDialog(
            title = stringResource(R.string.action_new_playlist),
            confirmLabel = stringResource(R.string.action_create),
            initial = "",
            error = state.nameError,
            onDismiss = viewModel::dismissCreate,
            onConfirm = viewModel::createAndAdd,
        )
    }
}

@Composable
fun rememberPlaylistSnackbar(): SnackbarHostState = remember { SnackbarHostState() }
