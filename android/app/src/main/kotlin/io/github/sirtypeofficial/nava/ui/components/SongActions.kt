// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.sirtypeofficial.nava.R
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
