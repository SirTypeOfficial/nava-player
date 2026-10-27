// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import kotlinx.coroutines.launch

@Composable
fun WithSnackbar(
    modifier: Modifier = Modifier,
    content: @Composable (report: (String) -> Unit) -> Unit,
) {
    val host = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    Box(modifier) {
        content { message -> scope.launch { host.showSnackbar(message) } }
        SnackbarHost(hostState = host, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun SongOverflow(
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    favorite: Boolean? = null,
    onFavorite: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    extra: (@Composable (dismiss: () -> Unit) -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(NavaSpacing.touch)) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_song_menu))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_play_next)) },
                onClick = {
                    open = false
                    onPlayNext()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_add_to_queue)) },
                onClick = {
                    open = false
                    onAddToQueue()
                },
            )
            if (onFavorite != null) {
                DropdownMenuItem(
                    text = {
                        Text(stringResource(if (favorite == true) R.string.action_unfavorite else R.string.action_favorite))
                    },
                    leadingIcon = {
                        Icon(
                            if (favorite == true) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        open = false
                        onFavorite()
                    },
                )
            }
            if (onAddToPlaylist != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_add_to_playlist)) },
                    onClick = {
                        open = false
                        onAddToPlaylist()
                    },
                )
            }
            val more = extra
            if (more != null) more { open = false }
        }
    }
}

@Composable
fun songActionReporter(
    report: (String) -> Unit,
    onPlayNext: (Int) -> Unit,
    onAddToQueue: (Int) -> Unit,
): Pair<(Int) -> Unit, (Int) -> Unit> {
    val next = stringResource(R.string.snackbar_play_next)
    val added = stringResource(R.string.snackbar_added_to_queue)
    return { index: Int ->
        onPlayNext(index)
        report(next)
    } to { index: Int ->
        onAddToQueue(index)
        report(added)
    }
}
