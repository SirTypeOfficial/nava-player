// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import java.util.ArrayList

enum class ShellSelect {
    Switched,
    PoppedToRoot,
    AtRoot,
}

/**
 * Switches tabs with a saved back stack. Re-tapping the current tab pops to
 * that tab's root. Re-tapping the root is [ShellSelect.AtRoot].
 *
 * Navigation's `popUpTo(start) { saveState = true }` writes a null stack when
 * nothing sits above Home. The next [NavHostController.popBackStack] then
 * removes Home and returns false. Tabs are remembered on Home's saved state
 * instead, and a switch only pops screens above Home.
 */
fun NavHostController.selectShellDestination(route: String): ShellSelect {
    val entries = currentBackStack.value
    val owner = shellStackOwner(entries.map { it.destination.route })
    if (owner == route) {
        if (currentDestination?.route == route) return ShellSelect.AtRoot
        val popped = popBackStack(route, inclusive = false)
        return if (popped) ShellSelect.PoppedToRoot else ShellSelect.AtRoot
    }
    val start = graph.findStartDestination()
    val startRoute = start.route ?: ShellTab.Home.route
    shellHandle(start.id)[stackKey(owner)] = ArrayList(routesAbove(entries, owner))
    if (currentDestination?.id != start.id) {
        popBackStack(start.id, inclusive = false, saveState = false)
    }
    shellHandle(start.id).get<ArrayList<String>>(stackKey(route)).orEmpty().let { saved ->
        if (route != startRoute) {
            navigate(route) { launchSingleTop = true }
        }
        saved.forEach { savedRoute ->
            navigate(savedRoute) { launchSingleTop = true }
        }
    }
    return ShellSelect.Switched
}

private fun NavHostController.shellHandle(startId: Int): SavedStateHandle =
    getBackStackEntry(startId).savedStateHandle

private fun stackKey(owner: String): String = "nava.shell.$owner"

private fun routesAbove(entries: List<NavBackStackEntry>, owner: String): List<String> {
    val index = entries.indexOfLast { it.destination.route == owner }
    if (index < 0) return emptyList()
    return entries.drop(index + 1).mapNotNull { filledRoute(it) }
}

private fun filledRoute(entry: NavBackStackEntry): String? {
    val pattern = entry.destination.route ?: return null
    if (!pattern.contains('{')) return pattern
    val args = entry.arguments ?: return null
    var missing = false
    val filled = Regex("\\{([^}]+)\\}").replace(pattern) { match ->
        val raw = args.getString(match.groupValues[1])
        if (raw == null) {
            missing = true
            match.value
        } else {
            Uri.encode(raw)
        }
    }
    return if (missing) null else filled
}
