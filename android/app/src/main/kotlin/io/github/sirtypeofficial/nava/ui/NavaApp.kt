// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package io.github.sirtypeofficial.nava.ui

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.local.platform.localLyricsReader
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.ui.home.HomeRoute
import io.github.sirtypeofficial.nava.ui.library.AlbumRoute
import io.github.sirtypeofficial.nava.ui.library.ArtistRoute
import io.github.sirtypeofficial.nava.ui.library.FolderListRoute
import io.github.sirtypeofficial.nava.ui.library.FolderSongsRoute
import io.github.sirtypeofficial.nava.ui.library.LibraryRoute
import io.github.sirtypeofficial.nava.ui.library.LibraryTab
import io.github.sirtypeofficial.nava.ui.library.TELEGRAM_SECTION_ID
import io.github.sirtypeofficial.nava.ui.library.TelegramGroupSongsRoute
import io.github.sirtypeofficial.nava.ui.library.TelegramGroupsRoute
import io.github.sirtypeofficial.nava.ui.playlist.LocalSongActions
import io.github.sirtypeofficial.nava.ui.playlist.PlaylistDetailRoute
import io.github.sirtypeofficial.nava.ui.playlist.SmartList
import io.github.sirtypeofficial.nava.ui.playlist.SongActionsController
import io.github.sirtypeofficial.nava.ui.playlist.SongActionsHost
import io.github.sirtypeofficial.nava.ui.playlist.SongActionsViewModel
import io.github.sirtypeofficial.nava.ui.playlist.rememberPlaylistSnackbar
import io.github.sirtypeofficial.nava.ui.components.reducedMotion
import io.github.sirtypeofficial.nava.ui.player.MiniPlayer
import io.github.sirtypeofficial.nava.ui.search.SearchRoute
import io.github.sirtypeofficial.nava.ui.settings.HIDDEN_ITEMS_ROUTE
import io.github.sirtypeofficial.nava.ui.settings.HiddenItemsRoute
import io.github.sirtypeofficial.nava.ui.settings.SettingsDestination
import io.github.sirtypeofficial.nava.ui.settings.SettingsDestinationRoute
import io.github.sirtypeofficial.nava.ui.settings.SettingsRootRoute
import io.github.sirtypeofficial.nava.ui.settings.settingsViewModel
import io.github.sirtypeofficial.nava.ui.telegram.TelegramRoute
import io.github.sirtypeofficial.nava.ui.player.NowPlayingScreen
import io.github.sirtypeofficial.nava.ui.player.NowPlayingViewModel
import io.github.sirtypeofficial.nava.ui.player.SleepTimerActions
import org.koin.core.context.GlobalContext

private const val HOME = "home"
private const val LIBRARY = "library"
private const val FOLDERS = "folders"
private const val TELEGRAM_MUSIC = "library/telegram"
private const val SEARCH = "search"
private const val SETTINGS = "settings"
private const val TELEGRAM = "settings/telegram"
private const val TELEGRAM_KEYS = "settings/telegram/keys"
private const val NOW = "now"

private enum class MainTab(val route: String, val label: Int) {
    Home(HOME, R.string.nav_home),
    Library(LIBRARY, R.string.nav_library),
    Search(SEARCH, R.string.nav_search),
    Settings(SETTINGS, R.string.nav_settings),
}

@Composable
fun NavaApp(openNowPlayingRequest: Int = 0) {
    val context = LocalContext.current
    val nav = rememberNavController()
    LaunchedEffect(openNowPlayingRequest) {
        if (openNowPlayingRequest > 0) {
            nav.navigate(NOW) { launchSingleTop = true }
        }
    }
    val koin = remember { GlobalContext.get() }
    val nowPlaying = viewModel {
        NowPlayingViewModel(
            repository = koin.get(),
            player = koin.get(),
            favorites = koin.get(),
            sleep = koin.get(),
            settings = koin.get(),
            ioDispatcher = koin.get<NavaDispatchers>().io,
            lyricsReader = localLyricsReader(context.contentResolver),
        )
    }
    val songActions = viewModel {
        SongActionsViewModel(
            favorites = koin.get(),
            playlists = koin.get(),
            ioDispatcher = koin.get<NavaDispatchers>().io,
        )
    }
    val songState by songActions.state.collectAsStateWithLifecycle()
    val songController = remember(songActions, songState.favoriteKeys) {
        SongActionsController(songActions, songState.favoriteKeys)
    }
    val playlistSnackbar = rememberPlaylistSnackbar()
    val playerState by nowPlaying.state.collectAsStateWithLifecycle()
    val lyricsState by nowPlaying.lyrics.collectAsStateWithLifecycle()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val onNowPlaying = route == NOW
    val reduced = reducedMotion()
    val fade = tween<Float>(if (reduced) 0 else 200)
    CompositionLocalProvider(LocalSongActions provides songController) {
    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
    val sharedScope = this
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
    Column(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = nav,
            startDestination = HOME,
            modifier = Modifier.weight(1f),
        ) {
            composable(HOME) {
                HomeRoute(
                    onAlbum = { nav.navigate(albumRoute(it)) },
                    onPlaylist = { nav.navigate(userPlaylistRoute(it)) },
                    onSmartPlaylist = { nav.navigate(smartPlaylistRoute(it)) },
                    onTelegram = { nav.navigate(TELEGRAM) { launchSingleTop = true } },
                )
            }
            composable(LIBRARY) {
                LibraryRoute(
                    onAlbum = { nav.navigate(albumRoute(it)) },
                    onArtist = { nav.navigate(artistRoute(it)) },
                    onPlaylist = { nav.navigate(userPlaylistRoute(it)) },
                    onSmartPlaylist = { nav.navigate(smartPlaylistRoute(it)) },
                    onFolder = { openFolder(nav, it) },
                    onHiddenItems = { nav.navigate(HIDDEN_ITEMS_ROUTE) { launchSingleTop = true } },
                )
            }
            composable(SEARCH) {
                SearchRoute(
                    onAlbum = { nav.navigate(albumRoute(it)) },
                    onArtist = { nav.navigate(artistRoute(it)) },
                    onOpenArtists = { nav.openLibraryTab(LibraryTab.Artists) },
                    onOpenAlbums = { nav.openLibraryTab(LibraryTab.Albums) },
                    onOpenPlaylists = { nav.openLibraryTab(LibraryTab.Playlists) },
                    onOpenFolders = { nav.navigate(FOLDERS) { launchSingleTop = true } },
                    onOpenTelegram = { nav.navigate(TELEGRAM) { launchSingleTop = true } },
                )
            }
            composable(
                route = "library/tab/{tab}",
                arguments = listOf(navArgument("tab") { type = NavType.StringType }),
            ) { entry ->
                val tab = LibraryTab.entries.find { it.name == entry.arguments?.getString("tab") }
                LibraryRoute(
                    startTab = tab,
                    onAlbum = { nav.navigate(albumRoute(it)) },
                    onArtist = { nav.navigate(artistRoute(it)) },
                    onPlaylist = { nav.navigate(userPlaylistRoute(it)) },
                    onSmartPlaylist = { nav.navigate(smartPlaylistRoute(it)) },
                    onFolder = { openFolder(nav, it) },
                    onHiddenItems = { nav.navigate(HIDDEN_ITEMS_ROUTE) { launchSingleTop = true } },
                )
            }
            composable(FOLDERS) {
                FolderListRoute(
                    onBack = { nav.popBackStack() },
                    onFolder = { openFolder(nav, it) },
                )
            }
            composable(
                route = "folder/{path}",
                arguments = listOf(navArgument("path") { type = NavType.StringType }),
            ) { entry ->
                FolderSongsRoute(
                    folder = Uri.decode(entry.arguments?.getString("path").orEmpty()),
                    onBack = { nav.popBackStack() },
                )
            }
            composable(TELEGRAM_MUSIC) {
                TelegramGroupsRoute(
                    onBack = { nav.popBackStack() },
                    onGroup = { id -> nav.navigate(telegramGroupRoute(id)) },
                )
            }
            composable(
                route = "library/telegram/group/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                TelegramGroupSongsRoute(
                    groupId = Uri.decode(entry.arguments?.getString("id").orEmpty()),
                    onBack = { nav.popBackStack() },
                )
            }
            composable(HIDDEN_ITEMS_ROUTE) {
                HiddenItemsRoute(onBack = { nav.popBackStack() })
            }
            composable(SETTINGS) { entry ->
                SettingsRootRoute(
                    viewModel = settingsViewModel(entry),
                    onOpen = { destination ->
                        nav.navigate(destination.route) { launchSingleTop = true }
                    },
                    onTelegram = { nav.navigate(TELEGRAM) { launchSingleTop = true } },
                )
            }
            val graph = this
            SettingsDestination.entries.forEach { destination ->
                graph.composable(destination.route) { entry ->
                    val parent = remember(entry) { nav.getBackStackEntry(SETTINGS) }
                    SettingsDestinationRoute(
                        destination = destination,
                        onBack = { nav.popBackStack() },
                        onOpenFolders = {
                            nav.navigate(SettingsDestination.Folders.route) { launchSingleTop = true }
                        },
                        onOpenHidden = {
                            nav.navigate(HIDDEN_ITEMS_ROUTE) { launchSingleTop = true }
                        },
                        viewModel = settingsViewModel(parent),
                    )
                }
            }
            composable(TELEGRAM) {
                TelegramRoute(
                    onBack = { nav.popBackStack() },
                    onOpenAdvanced = { nav.navigate(TELEGRAM_KEYS) { launchSingleTop = true } },
                )
            }
            composable(TELEGRAM_KEYS) {
                TelegramRoute(onBack = { nav.popBackStack() }, credentialOverride = true)
            }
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
            composable(
                route = "playlist/user/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                PlaylistDetailRoute(
                    playlistId = Uri.decode(entry.arguments?.getString("id").orEmpty()),
                    smart = null,
                    onBack = { nav.popBackStack() },
                )
            }
            composable(
                route = "playlist/smart/{kind}",
                arguments = listOf(navArgument("kind") { type = NavType.StringType }),
            ) { entry ->
                PlaylistDetailRoute(
                    playlistId = null,
                    smart = SmartList.fromRoute(entry.arguments?.getString("kind")),
                    onBack = { nav.popBackStack() },
                )
            }
            composable(
                route = NOW,
                enterTransition = { fadeIn(fade) },
                exitTransition = { fadeOut(fade) },
                popEnterTransition = { fadeIn(fade) },
                popExitTransition = { fadeOut(fade) },
            ) {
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
                    onFavorite = nowPlaying::toggleFavorite,
                    onPlayNext = nowPlaying::playNextAt,
                    onAddToQueue = nowPlaying::addToQueueAt,
                    sleepActions = SleepTimerActions(
                        startMinutes = nowPlaying::startSleepMinutes,
                        startEndOfTrack = nowPlaying::startSleepEndOfTrack,
                        setFade = nowPlaying::setSleepFade,
                        extend = nowPlaying::extendSleep,
                        cancel = nowPlaying::cancelSleep,
                    ),
                    lyrics = lyricsState,
                    onShowLyrics = nowPlaying::showLyrics,
                    onHideLyrics = nowPlaying::hideLyrics,
                    sharedTransitionScope = sharedScope,
                    animatedVisibilityScope = this,
                )
            }
        }
        AnimatedVisibility(
            visible = !onNowPlaying && playerState.hasTrack,
            enter = fadeIn(fade),
            exit = fadeOut(fade),
        ) {
            MiniPlayer(
                state = playerState,
                onOpen = { nav.navigate(NOW) { launchSingleTop = true } },
                onToggle = nowPlaying::toggle,
                onPrevious = nowPlaying::previous,
                onNext = nowPlaying::next,
                sharedTransitionScope = sharedScope,
                animatedVisibilityScope = this,
            )
        }
        if (!onNowPlaying) {
            NavaBottomBar(
                selected = selectedTab(route),
                onSelect = { tab -> nav.openTab(tab.route) },
            )
        }
    }
        SongActionsHost(songActions, playlistSnackbar)
        SnackbarHost(
            hostState = playlistSnackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (onNowPlaying) NavaSpacing.lg else 96.dp),
        )
    }
    }
    }
}

@Composable
private fun NavaBottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = Color.Transparent,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        MainTab.entries.forEach { tab ->
            val on = selected == tab
            NavigationBarItem(
                selected = on,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon(), contentDescription = null) },
                label = {
                    Text(
                        stringResource(tab.label),
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    )
                },
                colors = colors,
            )
        }
    }
}

private fun NavHostController.openLibraryTab(tab: LibraryTab) {
    navigate("library/tab/${tab.name}") { launchSingleTop = true }
}

private fun folderRoute(path: String): String = "folder/${Uri.encode(path)}"

private fun telegramGroupRoute(id: String): String = "library/telegram/group/${Uri.encode(id)}"

private fun openFolder(nav: NavHostController, path: String) {
    if (path == TELEGRAM_SECTION_ID) {
        nav.navigate(TELEGRAM_MUSIC) { launchSingleTop = true }
    } else {
        nav.navigate(folderRoute(path))
    }
}

private fun NavHostController.openTab(route: String) {
    val current = currentDestination?.route
    if (route == SETTINGS && current != null && current != SETTINGS && current.startsWith("$SETTINGS/")) {
        if (popBackStack(SETTINGS, inclusive = false)) return
    }
    navigate(route) {
        popUpTo(HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun selectedTab(route: String?): MainTab = when {
    route == null || route == HOME -> MainTab.Home
    route == LIBRARY || route.startsWith("library/") || route.startsWith("folder") ||
        route.startsWith("album") || route.startsWith("artist") || route.startsWith("playlist") -> MainTab.Library
    route.startsWith(SEARCH) -> MainTab.Search
    route.startsWith(SETTINGS) -> MainTab.Settings
    else -> MainTab.Home
}

private fun albumRoute(id: String): String = "album/${Uri.encode(id)}"

private fun userPlaylistRoute(id: String): String = "playlist/user/${Uri.encode(id)}"

private fun smartPlaylistRoute(list: SmartList): String = "playlist/smart/${list.route}"

private fun artistRoute(id: String): String = "artist/${Uri.encode(id)}"

private fun MainTab.icon() = when (this) {
    MainTab.Home -> Icons.Filled.Home
    MainTab.Library -> Icons.Filled.LibraryMusic
    MainTab.Search -> Icons.Filled.Search
    MainTab.Settings -> Icons.Filled.Settings
}
