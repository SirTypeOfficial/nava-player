// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import io.github.sirtypeofficial.nava.designsystem.LocalNavaShapes
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.designsystem.NavaColorTokens
import io.github.sirtypeofficial.nava.designsystem.NavaMotion
import io.github.sirtypeofficial.nava.designsystem.readableAccent

/**
 * Visible time for every snackbar, including one with an Undo action.
 * Material [SnackbarDuration.Short] is 4 seconds, the same value as [NavaMotion.snackbarMs].
 * Passing no duration lets an action label stay up forever.
 */
fun navaSnackbarDuration(): SnackbarDuration = SnackbarDuration.Short

/** Elevated fill, primary text, and a primary action that still clears 4.5:1. */
data class NavaSnackbarColors(
    val container: Color,
    val content: Color,
    val action: Color,
)

fun navaSnackbarColors(colors: NavaColorTokens): NavaSnackbarColors = NavaSnackbarColors(
    container = colors.elevated,
    content = colors.textPrimary,
    action = readableAccent(colors.primary, colors.elevated, colors.textPrimary),
)

@Composable
fun NavaSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val painted = navaSnackbarColors(LocalNavaTokens.current.colors)
    val corner = LocalNavaShapes.current.medium
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            modifier = Modifier.semantics { testTag = "nava-snackbar" },
            shape = RoundedCornerShape(corner),
            containerColor = painted.container,
            contentColor = painted.content,
            actionColor = painted.action,
            actionContentColor = painted.action,
            dismissActionContentColor = painted.content,
        )
    }
}

/** Milliseconds Material keeps [duration] on screen before accessibility adjustments. */
fun navaSnackbarTimeoutMs(duration: SnackbarDuration = navaSnackbarDuration()): Long = when (duration) {
    SnackbarDuration.Short -> NavaMotion().snackbarMs.toLong()
    SnackbarDuration.Long -> 10_000L
    SnackbarDuration.Indefinite -> Long.MAX_VALUE
}

fun snackbarDismissedByNavigation(previousRoute: String?, route: String?): Boolean {
    if (previousRoute == null || route == null) return false
    return previousRoute != route
}

private class SnackbarRouteMemory {
    var route: String? = null
}

@Composable
fun DismissSnackbarOnNavigation(host: SnackbarHostState, route: String?) {
    val memory = remember { SnackbarRouteMemory() }
    val previous = memory.route
    // Runs after the frame that landed on [route]. A remembered field, not a
    // coroutine, so the snackbar timeout cannot delay this.
    SideEffect {
        if (snackbarDismissedByNavigation(previous, route)) {
            host.currentSnackbarData?.dismiss()
        }
    }
    memory.route = route
}
