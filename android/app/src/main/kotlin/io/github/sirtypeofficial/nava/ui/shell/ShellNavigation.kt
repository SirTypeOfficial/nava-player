// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import android.annotation.SuppressLint
import androidx.navigation.NavGraph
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
 *
 * An empty save (nothing above the start destination) records a null stack for
 * Home. The next [popBackStack] then drops Home and still returns false.
 * Save only when another screen actually sits above the start destination.
 *
 * [currentBackStack] is library-group. The public visible-entries flow is only the
 * resumed destination, so it cannot name the tab that still sits under a nested screen.
 */
@SuppressLint("RestrictedApi")
fun NavHostController.selectShellDestination(route: String): ShellSelect {
    val entries = currentBackStack.value
    if (shellStackOwner(entries.map { it.destination.route }) != route) {
        val start = graph.findStartDestination()
        val startRoute = start.route ?: ShellTab.Home.route
        val save = entries.any { entry ->
            val destination = entry.destination
            destination !is NavGraph && destination.id != start.id
        }
        val routes = entries.map { it.destination.route }
        val startOnStack = routeOnBackStack(routes, startRoute)
        navigate(route) {
            if (startOnStack) {
                popUpTo(startRoute) { saveState = save }
            }
            launchSingleTop = true
            restoreState = true
        }
        return ShellSelect.Switched
    }
    if (currentDestination?.route == route) return ShellSelect.AtRoot
    val routes = entries.map { it.destination.route }
    if (!routeOnBackStack(routes, route)) {
        navigate(route) {
            launchSingleTop = true
            restoreState = true
        }
        return ShellSelect.Switched
    }
    val popped = popBackStack(route, inclusive = false)
    return if (popped) ShellSelect.PoppedToRoot else ShellSelect.AtRoot
}
