// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.ui.library.AlbumRoute
import io.github.sirtypeofficial.nava.ui.library.ArtistRoute
import io.github.sirtypeofficial.nava.ui.library.LibraryRoute
import io.github.sirtypeofficial.nava.ui.player.MiniPlayer
import io.github.sirtypeofficial.nava.ui.search.SearchRoute
import io.github.sirtypeofficial.nava.ui.settings.SettingsRoute
import io.github.sirtypeofficial.nava.ui.telegram.TelegramRoute
import io.github.sirtypeofficial.nava.ui.player.NowPlayingScreen
import io.github.sirtypeofficial.nava.ui.player.NowPlayingViewModel
import org.koin.core.context.GlobalContext

private const val LIBRARY = "library"
private const val SEARCH = "search"
private const val SETTINGS = "settings"
private const val TELEGRAM = "settings/telegram"
private const val NOW = "now"

private enum class MainTab(val route: String, val label: Int) {
    Library(LIBRARY, R.string.nav_library),
    Search(SEARCH, R.string.nav_search),
    Settings(SETTINGS, R.string.nav_settings),
}

@Composable
fun NavaApp() {
    val nav = rememberNavController()
    val koin = remember { GlobalContext.get() }
    val nowPlaying = viewModel {
        NowPlayingViewModel(repository = koin.get(), player = koin.get())
    }
    val playerState by nowPlaying.state.collectAsStateWithLifecycle()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val onNowPlaying = route == NOW
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        NavHost(
            navController = nav,
            startDestination = LIBRARY,
            modifier = Modifier.weight(1f),
        ) {
            composable(LIBRARY) {
                LibraryRoute(
                    onAlbum = { nav.navigate(albumRoute(it)) },
                    onArtist = { nav.navigate(artistRoute(it)) },
                )
            }
            composable(SEARCH) {
                SearchRoute(
                    onAlbum = { nav.navigate(albumRoute(it)) },
                    onArtist = { nav.navigate(artistRoute(it)) },
                )
            }
            composable(SETTINGS) {
                SettingsRoute(onTelegram = { nav.navigate(TELEGRAM) { launchSingleTop = true } })
            }
            composable(TELEGRAM) { TelegramRoute(onBack = { nav.popBackStack() }) }
            composable(
                route = "album/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val id = Uri.decode(entry.arguments?.getString("id").orEmpty())
                AlbumRoute(
                    albumId = id,
                    onBack = { nav.popBackStack() },
                    onArtist = { nav.navigate(artistRoute(it)) },
                )
            }
            composable(
                route = "artist/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val id = Uri.decode(entry.arguments?.getString("id").orEmpty())
                ArtistRoute(
                    artistId = id,
                    onBack = { nav.popBackStack() },
                    onAlbum = { nav.navigate(albumRoute(it)) },
                )
            }
            composable(NOW) {
                NowPlayingScreen(
                    state = playerState,
                    onBack = { nav.popBackStack() },
                    onToggle = nowPlaying::toggle,
                    onPrevious = nowPlaying::previous,
                    onNext = nowPlaying::next,
                    onSeek = nowPlaying::seekTo,
                    onShuffle = nowPlaying::setShuffle,
                    onRepeat = nowPlaying::cycleRepeat,
                    onJump = nowPlaying::jumpTo,
                    onMove = nowPlaying::move,
                    onRemove = nowPlaying::removeAt,
                    onRetry = nowPlaying::retry,
                )
            }
        }
        if (!onNowPlaying && playerState.hasTrack) {
            MiniPlayer(
                state = playerState,
                onOpen = { nav.navigate(NOW) { launchSingleTop = true } },
                onToggle = nowPlaying::toggle,
            )
        }
        if (!onNowPlaying) {
            NavaBottomBar(
                selected = selectedTab(route),
                onSelect = { tab -> nav.openTab(tab.route) },
            )
        }
    }
}

@Composable
private fun NavaBottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    NavigationBar {
        MainTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selected == tab,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon(), contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}

private fun NavHostController.openTab(route: String) {
    navigate(route) {
        popUpTo(LIBRARY) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun selectedTab(route: String?): MainTab = when {
    route == null || route == LIBRARY || route.startsWith("album") || route.startsWith("artist") -> MainTab.Library
    route.startsWith(SEARCH) -> MainTab.Search
    route.startsWith(SETTINGS) -> MainTab.Settings
    else -> MainTab.Library
}

private fun albumRoute(id: String): String = "album/${Uri.encode(id)}"

private fun artistRoute(id: String): String = "artist/${Uri.encode(id)}"

private fun MainTab.icon() = when (this) {
    MainTab.Library -> Icons.Filled.LibraryMusic
    MainTab.Search -> Icons.Filled.Search
    MainTab.Settings -> Icons.Filled.Settings
}
