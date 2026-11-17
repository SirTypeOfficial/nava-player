// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import android.annotation.SuppressLint
import androidx.navigation.NavHostController

/**
 * True when [route] is a destination already on [routes].
 * [NavHostController.popBackStack] with a route throws if it is missing.
 */
fun routeOnBackStack(routes: List<String?>, route: String): Boolean = routes.any { it == route }

@SuppressLint("RestrictedApi")
fun NavHostController.backStackRoutes(): List<String?> =
    currentBackStack.value.map { it.destination.route }

/**
 * Pops to [route] when that destination is on the back stack.
 * Returns false without throwing when it is not.
 */
@SuppressLint("RestrictedApi")
fun NavHostController.popRouteIfPresent(route: String, inclusive: Boolean = false): Boolean {
    if (!routeOnBackStack(backStackRoutes(), route)) return false
    return popBackStack(route, inclusive = inclusive)
}
