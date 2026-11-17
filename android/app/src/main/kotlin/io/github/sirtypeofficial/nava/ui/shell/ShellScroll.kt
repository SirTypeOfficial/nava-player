// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import io.github.sirtypeofficial.nava.ui.components.reducedMotion

val LocalTabScrollToTop = compositionLocalOf { 0 }

val LocalSearchFocusRequest = compositionLocalOf { 0 }

@Composable
fun ApplyShellScroll(listState: LazyListState) {
    val request = LocalTabScrollToTop.current
    val reduced = reducedMotion()
    LaunchedEffect(request) {
        if (request <= 0) return@LaunchedEffect
        if (reduced) listState.scrollToItem(0) else listState.animateScrollToItem(0)
    }
}

@Composable
fun ApplyShellScroll(gridState: LazyGridState) {
    val request = LocalTabScrollToTop.current
    val reduced = reducedMotion()
    LaunchedEffect(request) {
        if (request <= 0) return@LaunchedEffect
        if (reduced) gridState.scrollToItem(0) else gridState.animateScrollToItem(0)
    }
}
