// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.shell

import androidx.annotation.StringRes
import io.github.sirtypeofficial.nava.R

enum class ShellTab(val route: String, @StringRes val label: Int) {
    Home("home", R.string.nav_home),
    Library("library", R.string.nav_library),
    Folders("folders", R.string.nav_folders),
}

const val SHELL_SEARCH_ROUTE = "search"

fun shellTabs(): List<ShellTab> = ShellTab.entries

fun shellTabFor(route: String?): ShellTab? = when {
    route == null || route == ShellTab.Home.route -> ShellTab.Home
    route == ShellTab.Folders.route ||
        route.startsWith("folder/") ||
        route.startsWith("library/telegram") -> ShellTab.Folders
    route == ShellTab.Library.route ||
        route.startsWith("library/") ||
        route.startsWith("album") ||
        route.startsWith("artist") ||
        route.startsWith("playlist") -> ShellTab.Library
    else -> null
}

fun shellSearchSelected(route: String?): Boolean =
    route == SHELL_SEARCH_ROUTE || route?.startsWith("$SHELL_SEARCH_ROUTE/") == true
