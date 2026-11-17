// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import android.annotation.SuppressLint
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import io.github.sirtypeofficial.nava.ui.shell.backStackRoutes
import io.github.sirtypeofficial.nava.ui.shell.routeOnBackStack

const val SETTINGS_ROUTE = "settings"

enum class SettingsBack {
    /** Settings is under this screen. Pop back to it. */
    PopToSettings,

    /** Settings is not on the stack. Pop only the current destination. */
    PopCurrent,
}

/**
 * Back from Sources. [PopToSettings] only when that route is actually on the stack.
 * [NavHostController.popBackStack] and [NavHostController.getBackStackEntry] throw
 * IllegalArgumentException when the route is missing.
 */
fun settingsBackAction(routes: List<String?>, current: String?): SettingsBack {
    val sources = current == SettingsDestination.Sources.route
    return if (sources && routeOnBackStack(routes, SETTINGS_ROUTE)) {
        SettingsBack.PopToSettings
    } else {
        SettingsBack.PopCurrent
    }
}

/** Gear tapped while a settings child is open and the settings root is still underneath. */
fun shouldReturnToSettingsRoot(routes: List<String?>, current: String?): Boolean =
    current != null &&
        current != SETTINGS_ROUTE &&
        current.startsWith("$SETTINGS_ROUTE/") &&
        routeOnBackStack(routes, SETTINGS_ROUTE)

@SuppressLint("RestrictedApi")
fun NavHostController.leaveSettingsScreen() {
    when (settingsBackAction(backStackRoutes(), currentDestination?.route)) {
        SettingsBack.PopToSettings -> popBackStack(SETTINGS_ROUTE, inclusive = false)
        SettingsBack.PopCurrent -> if (previousBackStackEntry != null) popBackStack()
    }
}

@SuppressLint("RestrictedApi")
fun NavHostController.openSettingsRoot() {
    val routes = backStackRoutes()
    if (shouldReturnToSettingsRoot(routes, currentDestination?.route)) {
        popBackStack(SETTINGS_ROUTE, inclusive = false)
        return
    }
    navigate(SETTINGS_ROUTE) { launchSingleTop = true }
}

/**
 * ViewModel store for a settings child. Uses the settings entry when it is on the
 * stack so the root and the child share one [io.github.sirtypeofficial.nava.ui.settings.SettingsViewModel].
 * The child entry is the owner when Sources (or any other child) was opened on its own.
 */
@SuppressLint("RestrictedApi")
fun NavHostController.settingsStoreOwner(fallback: NavBackStackEntry): NavBackStackEntry {
    if (!routeOnBackStack(backStackRoutes(), SETTINGS_ROUTE)) return fallback
    return getBackStackEntry(SETTINGS_ROUTE)
}
