// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

enum class ShellSelect {
    Switched,
    PoppedToRoot,
    AtRoot,
}

/**
 * Switches tabs with a saved back stack. Re-tapping the tab that already owns
 * the stack pops to that tab's root instead of restoring the screens just saved.
 */
fun NavHostController.selectShellDestination(route: String): ShellSelect {
    val routes = currentBackStack.value.map { it.destination.route }
    if (shellStackOwner(routes) != route) {
        val startRoute = graph.findStartDestination().route ?: ShellTab.Home.route
        navigate(route) {
            popUpTo(startRoute) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        return ShellSelect.Switched
    }
    if (currentDestination?.route == route) return ShellSelect.AtRoot
    val popped = popBackStack(route, inclusive = false)
    return if (popped) ShellSelect.PoppedToRoot else ShellSelect.AtRoot
}
