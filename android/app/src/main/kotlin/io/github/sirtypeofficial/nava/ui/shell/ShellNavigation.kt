// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import android.annotation.SuppressLint
import androidx.navigation.NavGraph
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import java.util.WeakHashMap

enum class ShellSelect {
    Switched,
    PoppedToRoot,
    AtRoot,
}

/**
 * True when Home's nested screens were saved on the way out.
 * Returning to a Home that was only the start destination must not restore:
 * that saved state was never written, and restoring it clears the Compose back stack.
 */
private val homeNestedSaved = WeakHashMap<NavHostController, Boolean>()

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
    val routes = entries.map { it.destination.route }
    if (shellStackOwner(routes) != route) {
        val start = graph.findStartDestination()
        val startRoute = start.route ?: ShellTab.Home.route
        val save = entries.any { entry ->
            val destination = entry.destination
            destination !is NavGraph && destination.id != start.id
        }
        val startOnStack = routeOnBackStack(routes, startRoute)
        val restoreHomeNested = homeNestedSaved[this] == true
        if (shellStackOwner(routes) == startRoute) {
            homeNestedSaved[this] = save
        }
        // Home is the graph start. navigate(home) { popUpTo(home route) { saveState }; restoreState }
        // stores state under a different id than the composable, then restores an empty
        // ComposeNavigator stack. The route stays "home" and the screen draws nothing.
        // Pop to the live entry by destination id. saveState keeps the tab we left.
        if (route == startRoute && startOnStack && !restoreHomeNested) {
            if (popBackStack(start.id, false, save)) return ShellSelect.Switched
        }
        navigate(route) {
            if (startOnStack) {
                popUpTo(start.id) { saveState = save }
            }
            launchSingleTop = true
            restoreState = route != startRoute || restoreHomeNested
        }
        if (route == startRoute) homeNestedSaved[this] = false
        return ShellSelect.Switched
    }
    if (currentDestination?.route == route) return ShellSelect.AtRoot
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

/**
 * A navigation entry for [SHELL_SEARCH_ROUTE] is not a screen.
 * Leave it and show Home, which is the screen the overlay covers.
 */
@SuppressLint("RestrictedApi")
fun NavHostController.consumeSearchEntry() {
    if (!shellSearchSelected(currentDestination?.route)) return
    selectShellDestination(ShellTab.Home.route)
    if (shellSearchSelected(currentDestination?.route)) popBackStack()
}
