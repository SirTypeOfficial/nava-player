// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package io.github.sirtypeofficial.nava.ui

import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.sirtypeofficial.nava.designsystem.LocalNavaGlass
import io.github.sirtypeofficial.nava.designsystem.LocalNavaSpacing
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.designsystem.NavaShell
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.designsystem.NavaTokens
import io.github.sirtypeofficial.nava.ui.shell.LocalTabScrollToTop
import io.github.sirtypeofficial.nava.ui.shell.SHELL_SEARCH_ROUTE
import io.github.sirtypeofficial.nava.ui.shell.ShellChrome
import io.github.sirtypeofficial.nava.ui.shell.ShellSelect
import io.github.sirtypeofficial.nava.ui.shell.ShellTab
import io.github.sirtypeofficial.nava.ui.shell.activeShellTab
import io.github.sirtypeofficial.nava.ui.shell.consumeSearchEntry
import io.github.sirtypeofficial.nava.ui.shell.selectShellDestination
import io.github.sirtypeofficial.nava.local.ShizukuAvailability
import io.github.sirtypeofficial.nava.local.platform.ShizukuAudioGate
import io.github.sirtypeofficial.nava.BuildConfig
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.library.PinnedFolderKind
import io.github.sirtypeofficial.nava.library.PlaylistRepository
import io.github.sirtypeofficial.nava.library.ResolvedPlayback
import io.github.sirtypeofficial.nava.shortcuts.ShortcutLaunch
import io.github.sirtypeofficial.nava.local.platform.localLyricsReader
import io.github.sirtypeofficial.nava.settings.lrcLibUserAgent
import io.github.sirtypeofficial.nava.ui.player.FileLyricsCache
import io.github.sirtypeofficial.nava.ui.player.LrcLibHttp
import java.io.File
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.settings.RowSwipeAction
import io.github.sirtypeofficial.nava.settings.RowSwipeSettings
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.ui.access.AUDIO_PERMISSION_HANDLED
import io.github.sirtypeofficial.nava.ui.access.AndroidDevicePermissions
import io.github.sirtypeofficial.nava.ui.access.AudioAccess
import io.github.sirtypeofficial.nava.ui.access.MusicAccessGate
import io.github.sirtypeofficial.nava.ui.access.MusicAccessScreen
import io.github.sirtypeofficial.nava.ui.access.musicAccessGate
import io.github.sirtypeofficial.nava.ui.access.applicationSettingsIntent
import io.github.sirtypeofficial.nava.ui.access.audioAccess
import io.github.sirtypeofficial.nava.ui.access.audioPermission
import io.github.sirtypeofficial.nava.ui.access.findActivity
import io.github.sirtypeofficial.nava.ui.access.notificationPermission
import io.github.sirtypeofficial.nava.ui.home.HomeRoute
import io.github.sirtypeofficial.nava.ui.library.AlbumRoute
import io.github.sirtypeofficial.nava.ui.library.ArtistRoute
import io.github.sirtypeofficial.nava.ui.library.FolderListRoute
import io.github.sirtypeofficial.nava.ui.library.GoToFolderRoute
import io.github.sirtypeofficial.nava.ui.library.goToFolderRoute
import io.github.sirtypeofficial.nava.ui.library.goToFolderTarget
import io.github.sirtypeofficial.nava.ui.library.FolderSongsRoute
import io.github.sirtypeofficial.nava.ui.components.DismissSnackbarOnNavigation
import io.github.sirtypeofficial.nava.ui.library.LibraryHomeRoute
import io.github.sirtypeofficial.nava.ui.library.LibraryListRoute
import io.github.sirtypeofficial.nava.ui.library.LibrarySection
import io.github.sirtypeofficial.nava.ui.library.libraryListRoute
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
import io.github.sirtypeofficial.nava.ui.components.LocalShizukuPlaybackReady
import io.github.sirtypeofficial.nava.ui.components.LocalSongSwipe
import io.github.sirtypeofficial.nava.ui.components.SongSwipeController
import io.github.sirtypeofficial.nava.ui.components.LocalPlayingArt
import io.github.sirtypeofficial.nava.ui.components.PlayingArt
import io.github.sirtypeofficial.nava.ui.components.LocalTrackContext
import io.github.sirtypeofficial.nava.ui.components.LocalTrackDestinations
import io.github.sirtypeofficial.nava.ui.components.TrackContextController
import io.github.sirtypeofficial.nava.ui.components.TrackContextHost
import io.github.sirtypeofficial.nava.ui.components.TrackDestinations
import io.github.sirtypeofficial.nava.ui.components.TrackHideViewModel
import io.github.sirtypeofficial.nava.ui.components.expandEnter
import io.github.sirtypeofficial.nava.ui.components.expandExit
import io.github.sirtypeofficial.nava.ui.components.routeEnter
import io.github.sirtypeofficial.nava.ui.components.routeExit
import io.github.sirtypeofficial.nava.ui.player.MiniPlayer
import io.github.sirtypeofficial.nava.ui.player.openAudioOutput
import io.github.sirtypeofficial.nava.ui.player.shareLocalTrack
import io.github.sirtypeofficial.nava.ui.search.SearchEntry
import io.github.sirtypeofficial.nava.ui.search.SearchOverlayLayer
import io.github.sirtypeofficial.nava.ui.search.SearchRoute
import io.github.sirtypeofficial.nava.ui.search.searchBackdropBlur
import io.github.sirtypeofficial.nava.ui.settings.HIDDEN_ITEMS_ROUTE
import io.github.sirtypeofficial.nava.ui.settings.HiddenItemsRoute
import io.github.sirtypeofficial.nava.ui.settings.SETTINGS_ROUTE
import io.github.sirtypeofficial.nava.ui.settings.SettingsDestination
import io.github.sirtypeofficial.nava.ui.settings.SettingsDestinationRoute
import io.github.sirtypeofficial.nava.ui.settings.SettingsRootRoute
import io.github.sirtypeofficial.nava.ui.settings.leaveSettingsScreen
import io.github.sirtypeofficial.nava.ui.settings.openSettingsRoot
import io.github.sirtypeofficial.nava.ui.settings.settingsStoreOwner
import io.github.sirtypeofficial.nava.ui.settings.LocalSettingsAnchor
import io.github.sirtypeofficial.nava.ui.settings.SettingsAnchorState
import io.github.sirtypeofficial.nava.ui.settings.settingsViewModel
import io.github.sirtypeofficial.nava.TELEGRAM_LIBRARY_ROUTE
import io.github.sirtypeofficial.nava.TELEGRAM_SIGN_IN_ROUTE
import io.github.sirtypeofficial.nava.telegramSignInRouteOrNull
import io.github.sirtypeofficial.nava.ui.telegram.TelegramRoute
import io.github.sirtypeofficial.nava.ui.player.NowPlayingScreen
import io.github.sirtypeofficial.nava.ui.player.NowPlayingViewModel
import io.github.sirtypeofficial.nava.ui.player.SleepTimerActions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

private const val TELEGRAM_MUSIC = TELEGRAM_LIBRARY_ROUTE
private const val SETTINGS = SETTINGS_ROUTE
private const val TELEGRAM = TELEGRAM_SIGN_IN_ROUTE
private const val TELEGRAM_KEYS = "settings/telegram/keys"

@Composable
fun NavaApp(
    openNowPlayingRequest: Int = 0,
    shortcutLaunch: ShortcutLaunch? = null,
) {
    val context = LocalContext.current
    val nav = rememberNavController()
    var homeScroll by remember { mutableIntStateOf(0) }
    var libraryScroll by remember { mutableIntStateOf(0) }
    var foldersScroll by remember { mutableIntStateOf(0) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchFocus by remember { mutableIntStateOf(0) }
    var sheetOpen by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(searchOpen) {
        if (!searchOpen) {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
        }
    }
    LaunchedEffect(openNowPlayingRequest) {
        if (openNowPlayingRequest > 0) {
            searchOpen = false
            sheetOpen = true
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
            playlists = koin.get<PlaylistRepository>(),
            ioDispatcher = koin.get<NavaDispatchers>().io,
            lyricsReader = localLyricsReader(context.contentResolver),
            lyricsOnline = LrcLibHttp(lrcLibUserAgent(BuildConfig.VERSION_NAME))::lookup,
            lyricsStore = FileLyricsCache(File(context.cacheDir, "lyrics-lrclib")),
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
    val trackContext = remember { TrackContextController() }
    val trackHide = viewModel {
        TrackHideViewModel(
            library = koin.get(),
            ioDispatcher = koin.get<NavaDispatchers>().io,
        )
    }
    val playerState by nowPlaying.state.collectAsStateWithLifecycle()
    val shizuku by ShizukuAudioGate.availability.collectAsStateWithLifecycle()
    val audioPermissions = remember { AndroidDevicePermissions(context.applicationContext) }
    val library = remember { koin.get<LibraryRepository>() }
    val scope = rememberCoroutineScope()
    var audioGranted by remember { mutableStateOf(audioPermissions.audioGranted()) }
    var askedAudio by remember { mutableStateOf(false) }
    var requestHandled by remember { mutableStateOf(false) }
    var requestLoaded by remember { mutableStateOf(audioGranted) }
    fun markAccessHandled() {
        requestHandled = true
        requestLoaded = true
        scope.launch { library.writeMeta(AUDIO_PERMISSION_HANDLED, "1") }
    }
    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        askedAudio = true
        audioGranted = granted
        markAccessHandled()
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var askedNotification by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                audioGranted = audioPermissions.audioGranted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(playerState.isPlaying) {
        val permission = notificationPermission() ?: return@LaunchedEffect
        if (!playerState.isPlaying || askedNotification) return@LaunchedEffect
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@LaunchedEffect
        askedNotification = true
        val allowed = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        if (!allowed) notificationLauncher.launch(permission)
    }
    LaunchedEffect(Unit) {
        if (library.readMeta(AUDIO_PERMISSION_HANDLED) == "1") requestHandled = true
        requestLoaded = true
    }
    val accessGate = if (audioGranted) {
        MusicAccessGate.Ready
    } else if (!requestLoaded) {
        null
    } else {
        musicAccessGate(granted = false, requestHandled = requestHandled)
    }
    val showOnboarding = accessGate == MusicAccessGate.Onboarding
    val showRationale = context.findActivity()?.let { activity ->
        androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(activity, audioPermission())
    } == true
    val lyricsState by nowPlaying.lyrics.collectAsStateWithLifecycle()
    val savedQueueName = stringResource(R.string.queue_saved_name)
    val routes = nav.shellRoutes()
    DismissSnackbarOnNavigation(playlistSnackbar, routes.lastOrNull())
    val routeIn = routeEnter()
    val routeOut = routeExit()
    val sheetIn = expandEnter()
    val sheetOut = expandExit()
    val spacing = LocalNavaSpacing.current
    val rowSwipe by remember { koin.get<SettingsRepository>() }
        .rowSwipe
        .collectAsStateWithLifecycle(initialValue = RowSwipeSettings())
    val player = remember { koin.get<PlayerController>() }
    val likedMessage = stringResource(R.string.snackbar_liked)
    val unlikedMessage = stringResource(R.string.snackbar_unliked)
    val queuedMessage = stringResource(R.string.snackbar_added_to_queue)
    val nextMessage = stringResource(R.string.snackbar_play_next)
    val folderBlockedMessage = stringResource(R.string.snackbar_folder_unavailable)
    val settingsAnchor = remember { SettingsAnchorState() }
    val swipeController = SongSwipeController(rowSwipe) { target, action ->
        when (action) {
            RowSwipeAction.None -> Unit
            RowSwipeAction.Like -> {
                val was = songController.isFavorite(target.clusterKey)
                songController.toggle(target.clusterKey, target.favoriteSource)
                scope.launch {
                    playlistSnackbar.showSnackbar(if (was) unlikedMessage else likedMessage)
                }
            }
            RowSwipeAction.AddToQueue -> {
                player.addToQueue(CopyId(target.copyId))
                scope.launch { playlistSnackbar.showSnackbar(queuedMessage) }
            }
            RowSwipeAction.PlayNext -> {
                player.playNext(CopyId(target.copyId))
                scope.launch { playlistSnackbar.showSnackbar(nextMessage) }
            }
            RowSwipeAction.Hide -> trackHide.hide(target.copyId, target.mediaStoreId, target.label)
        }
    }
    CompositionLocalProvider(
        LocalSongActions provides songController,
        LocalSongSwipe provides swipeController,
        LocalSettingsAnchor provides settingsAnchor,
        LocalShizukuPlaybackReady provides (shizuku == ShizukuAvailability.Connected),
        LocalTrackContext provides trackContext,
        LocalPlayingArt provides PlayingArt(
            copyId = playerState.copyId,
            albumId = playerState.mediaStoreAlbumId,
            mediaStoreId = playerState.mediaStoreId,
        ),
        LocalTrackDestinations provides TrackDestinations(
            openAlbum = { id ->
                sheetOpen = false
                nav.navigate(albumRoute(id))
            },
            openArtist = { id ->
                sheetOpen = false
                nav.navigate(artistRoute(id))
            },
            openFolder = { argument ->
                sheetOpen = false
                nav.navigate(goToFolderRoute(argument)) { launchSingleTop = true }
            },
        ),
    ) {
    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
    val sharedScope = this
    val density = LocalDensity.current
    val showMini = !sheetOpen && playerState.hasTrack
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fallbackChrome = navInset + spacing.xs + NavaShell.navBar + if (showMini) NavaShell.miniPlayer else 0.dp
    var measuredChrome by remember { mutableStateOf(0.dp) }
    val chromePad = maxOf(fallbackChrome, measuredChrome)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .consumeWindowInsets(WindowInsets.navigationBars),
    ) {
        if (accessGate == null) {
            Box(Modifier.fillMaxSize())
        } else if (showOnboarding) {
            MusicAccessScreen(
                permanentlyDenied = audioAccess(false, askedAudio, showRationale) == AudioAccess.PermanentlyDenied,
                onAllow = {
                    if (audioAccess(false, askedAudio, showRationale) == AudioAccess.PermanentlyDenied) {
                        markAccessHandled()
                        context.startActivity(context.applicationSettingsIntent())
                    } else {
                        audioLauncher.launch(audioPermission())
                    }
                },
            )
        } else {
        val launch = shortcutLaunch
        LaunchedEffect(launch?.serial) {
            val target = launch?.target ?: return@LaunchedEffect
            searchOpen = false
            val route = when (target) {
                is ResolvedPlayback.LocalFolder -> "${folderRoute(target.key)}?play=${target.play}"
                is ResolvedPlayback.TelegramGroup -> "${telegramGroupRoute(target.key)}?play=${target.play}"
                is ResolvedPlayback.Playlist -> "${userPlaylistRoute(target.id)}?play=${target.play}"
            }
            nav.navigate(route) { launchSingleTop = true }
        }
        val searchBlur = if (searchOpen) {
            searchBackdropBlur(
                LocalNavaTokens.current.style,
                Build.VERSION.SDK_INT,
                LocalNavaGlass.current,
            )
        } else {
            0.dp
        }
        NavHost(
            navController = nav,
            startDestination = ShellTab.Home.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = chromePad)
                .then(if (searchBlur > 0.dp) Modifier.blur(searchBlur) else Modifier),
            enterTransition = { routeIn },
            exitTransition = { routeOut },
            popEnterTransition = { routeIn },
            popExitTransition = { routeOut },
        ) {
            composable(ShellTab.Home.route) {
                CompositionLocalProvider(LocalTabScrollToTop provides homeScroll) {
                HomeRoute(
                    onAlbum = { nav.navigate(albumRoute(it)) },
                    onPlaylist = { nav.navigate(userPlaylistRoute(it)) },
                    onSmartPlaylist = { nav.navigate(smartPlaylistRoute(it)) },
                    onTelegram = { nav.openTelegramSignIn() },
                    onSettings = { nav.openSettings() },
                    onOpenSources = { nav.navigate(SettingsDestination.Sources.route) { launchSingleTop = true } },
                    onOpenPinned = { folder ->
                        when (folder.kind) {
                            PinnedFolderKind.Local -> openFolder(nav, folder.folderKey)
                            PinnedFolderKind.TelegramGroup -> nav.navigate(telegramGroupRoute(folder.folderKey))
                        }
                    },
                )
                }
            }
            composable(ShellTab.Library.route) {
                CompositionLocalProvider(LocalTabScrollToTop provides libraryScroll) {
                LibraryHomeRoute(
                    onLiked = {
                        nav.navigate(smartPlaylistRoute(SmartList.Favorites)) { launchSingleTop = true }
                    },
                    onPlaylists = { nav.openLibraryList(LibrarySection.Playlists) },
                    onArtists = { nav.openLibraryList(LibrarySection.Artists) },
                    onAlbums = { nav.openLibraryList(LibrarySection.Albums) },
                    onSongs = { nav.openLibraryList(LibrarySection.Songs) },
                    onFolders = { nav.openLibraryList(LibrarySection.Folders) },
                    onTelegram = { nav.navigate(TELEGRAM_MUSIC) { launchSingleTop = true } },
                    onRecentlyPlayed = {
                        nav.navigate(smartPlaylistRoute(SmartList.RecentlyPlayed)) { launchSingleTop = true }
                    },
                    onRecentlyAdded = {
                        nav.navigate(smartPlaylistRoute(SmartList.RecentlyAdded)) { launchSingleTop = true }
                    },
                    onMostPlayed = {
                        nav.navigate(smartPlaylistRoute(SmartList.MostPlayed)) { launchSingleTop = true }
                    },
                    onRecentlyPicked = {
                        nav.navigate(smartPlaylistRoute(SmartList.RecentlyPicked)) { launchSingleTop = true }
                    },
                    onSettings = { nav.openSettings() },
                    onOpenPinned = { card ->
                        when (card.kind) {
                            PinnedFolderKind.Local -> openFolder(nav, card.key)
                            PinnedFolderKind.TelegramGroup -> nav.navigate(telegramGroupRoute(card.key))
                        }
                    },
                )
                }
            }
            composable(
                route = SHELL_SEARCH_ROUTE,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                SearchEntry {
                    searchOpen = true
                    searchFocus++
                    nav.consumeSearchEntry()
                }
            }
            LibrarySection.entries.forEach { section ->
                composable(libraryListRoute(section)) {
                    CompositionLocalProvider(LocalTabScrollToTop provides libraryScroll) {
                    LibraryListRoute(
                        section = section,
                        onBack = { nav.popBackStack() },
                        onOpenSongs = {
                            nav.navigate(libraryListRoute(LibrarySection.Songs)) { launchSingleTop = true }
                        },
                        onAlbum = { nav.navigate(albumRoute(it)) },
                        onArtist = { nav.navigate(artistRoute(it)) },
                        onPlaylist = { nav.navigate(userPlaylistRoute(it)) },
                        onSmartPlaylist = { nav.navigate(smartPlaylistRoute(it)) },
                        onFolder = { openFolder(nav, it) },
                        onHiddenItems = { nav.navigate(HIDDEN_ITEMS_ROUTE) { launchSingleTop = true } },
                        onSettings = { nav.openSettings() },
                    )
                    }
                }
            }
            composable(ShellTab.Folders.route) {
                CompositionLocalProvider(LocalTabScrollToTop provides foldersScroll) {
                FolderListRoute(
                    onFolder = { openFolder(nav, it) },
                )
                }
            }
            composable(
                route = "goto/{jump}",
                arguments = listOf(navArgument("jump") { type = NavType.StringType }),
            ) { entry ->
                GoToFolderRoute(
                    encoded = entry.arguments?.getString("jump").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onBlocked = {
                        nav.popBackStack()
                        scope.launch { playlistSnackbar.showSnackbar(folderBlockedMessage) }
                    },
                )
            }
            composable(
                route = "folder/{path}?play={play}",
                arguments = listOf(
                    navArgument("path") { type = NavType.StringType },
                    navArgument("play") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { entry ->
                FolderSongsRoute(
                    folder = Uri.decode(entry.arguments?.getString("path").orEmpty()),
                    onBack = { nav.popBackStack() },
                    autoPlay = entry.arguments?.getBoolean("play") == true,
                )
            }
            composable(TELEGRAM_MUSIC) {
                TelegramGroupsRoute(
                    onBack = { nav.popBackStack() },
                    onGroup = { id -> nav.navigate(telegramGroupRoute(id)) },
                )
            }
            composable(
                route = "library/telegram/group/{id}?play={play}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType },
                    navArgument("play") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { entry ->
                TelegramGroupSongsRoute(
                    groupId = Uri.decode(entry.arguments?.getString("id").orEmpty()),
                    onBack = { nav.popBackStack() },
                    autoPlay = entry.arguments?.getBoolean("play") == true,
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
                    onTelegram = { nav.openTelegramSignIn() },
                )
            }
            val graph = this
            SettingsDestination.entries.forEach { destination ->
                graph.composable(destination.route) { entry ->
                    val parent = remember(entry) { nav.settingsStoreOwner(entry) }
                    SettingsDestinationRoute(
                        destination = destination,
                        onBack = { nav.leaveSettingsScreen() },
                        onOpenFolders = {
                            nav.navigate(SettingsDestination.Folders.route) { launchSingleTop = true }
                        },
                        onOpenHidden = {
                            nav.navigate(HIDDEN_ITEMS_ROUTE) { launchSingleTop = true }
                        },
                        onOpenScanReport = {
                            nav.navigate(SettingsDestination.ScanReport.route) { launchSingleTop = true }
                        },
                        onOpenDebugLog = { nav.navigate(SettingsDestination.DebugLog.route) { launchSingleTop = true } },
                        viewModel = settingsViewModel(parent),
                    )
                }
            }
            // Sign-in routes stay registered. TelegramRoute shows no login while the flag is off.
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
                route = "playlist/user/{id}?play={play}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType },
                    navArgument("play") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { entry ->
                PlaylistDetailRoute(
                    playlistId = Uri.decode(entry.arguments?.getString("id").orEmpty()),
                    smart = null,
                    onBack = { nav.popBackStack() },
                    autoPlay = entry.arguments?.getBoolean("play") == true,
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
        }
        SearchOverlayLayer(
            open = searchOpen,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = chromePad),
        ) {
            SearchRoute(
                focusRequest = searchFocus,
                onAlbum = { id ->
                    searchOpen = false
                    nav.navigate(albumRoute(id))
                },
                onArtist = { id ->
                    searchOpen = false
                    nav.navigate(artistRoute(id))
                },
                onDismiss = { searchOpen = false },
            )
        }
        Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { size ->
                        measuredChrome = with(density) { size.height.toDp() }
                    }
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.sm)
                    .padding(bottom = spacing.xs),
            ) {
                AnimatedVisibility(
                    visible = showMini,
                    enter = routeIn,
                    exit = routeOut,
                ) {
                    MiniPlayer(
                        state = playerState,
                        onOpen = {
                            searchOpen = false
                            sheetOpen = true
                        },
                        onToggle = nowPlaying::toggle,
                        onPrevious = nowPlaying::previous,
                        onNext = nowPlaying::next,
                        sharedTransitionScope = sharedScope,
                        animatedVisibilityScope = this,
                    )
                }
                ShellChrome(
                    selected = activeShellTab(routes),
                    searchSelected = searchOpen,
                    onSelect = { tab ->
                        val searching = searchOpen
                        searchOpen = false
                        if (nav.selectShellDestination(tab.route) == ShellSelect.AtRoot && !searching) {
                            when (tab) {
                                ShellTab.Home -> homeScroll++
                                ShellTab.Library -> libraryScroll++
                                ShellTab.Folders -> foldersScroll++
                            }
                        }
                    },
                    onSearch = {
                        searchOpen = true
                        searchFocus++
                    },
                )
            }
        }
        AnimatedVisibility(
            visible = sheetOpen,
            modifier = Modifier.fillMaxSize(),
            enter = sheetIn,
            exit = sheetOut,
        ) {
            NowPlayingScreen(
                state = playerState,
                onBack = { sheetOpen = false },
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
                onOpenAlbum = { id ->
                    sheetOpen = false
                    nav.navigate(albumRoute(id))
                },
                onOpenArtist = { id ->
                    sheetOpen = false
                    nav.navigate(artistRoute(id))
                },
                onGoToFolder = {
                    val target = goToFolderTarget(
                        playerState.copyId.orEmpty(),
                        remoteOnly = playerState.source == SourceKind.Telegram,
                        folder = playerState.folder,
                    )
                    if (target != null) {
                        sheetOpen = false
                        nav.navigate(goToFolderRoute(target)) { launchSingleTop = true }
                    }
                },
                onAddToPlaylist = {
                    playerState.copyId?.let { songController.open(CopyId(it)) }
                },
                onShare = { context.shareLocalTrack(playerState.mediaStoreId, playerState.documentUri) },
                onAudioOutput = { context.openAudioOutput() },
                onSpeed = nowPlaying::setSpeed,
                onPitch = nowPlaying::setPitch,
                onAutoplay = nowPlaying::setAutoplay,
                onStopAtEnd = nowPlaying::setStopAtEnd,
                onSaveQueue = { nowPlaying.saveUpcoming(savedQueueName) },
                onClearQueue = nowPlaying::clearContinuing,
                sharedTransitionScope = sharedScope,
                animatedVisibilityScope = this,
            )
        }
        SongActionsHost(songActions, playlistSnackbar)
        TrackContextHost(trackContext, trackHide, playlistSnackbar)
        SnackbarHost(
            hostState = playlistSnackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (sheetOpen) NavaSpacing.lg else chromePad + NavaTokens.Space.s8),
        )
        }
    }
    }
}

// Library-group API. visibleEntries is only the resumed destination, so the pill
// would treat an album opened from Home as Library.
@SuppressLint("RestrictedApi")
@Composable
private fun NavHostController.shellRoutes(): List<String?> {
    val entries by currentBackStack.collectAsStateWithLifecycle()
    return entries.map { it.destination.route }
}

private fun NavHostController.openLibraryList(section: LibrarySection) {
    selectShellDestination(ShellTab.Library.route)
    val route = libraryListRoute(section)
    if (currentDestination?.route != route) {
        navigate(route) { launchSingleTop = true }
    }
}

private fun folderRoute(path: String): String = "folder/${Uri.encode(path)}"

private fun telegramGroupRoute(id: String): String = "library/telegram/group/${Uri.encode(id)}"

private fun NavHostController.openTelegramSignIn() {
    // Phone, QR, API keys, and chat selection are parked for 0.8.1+. Do not delete the route.
    val route = telegramSignInRouteOrNull() ?: return
    navigate(route) { launchSingleTop = true }
}

private fun openFolder(nav: NavHostController, path: String) {
    if (path == TELEGRAM_SECTION_ID) {
        nav.navigate(TELEGRAM_MUSIC) { launchSingleTop = true }
    } else {
        nav.navigate(folderRoute(path))
    }
}

private fun NavHostController.openSettings() {
    openSettingsRoot()
}

private fun albumRoute(id: String): String = "album/${Uri.encode(id)}"

private fun userPlaylistRoute(id: String): String = "playlist/user/${Uri.encode(id)}"

private fun smartPlaylistRoute(list: SmartList): String = "playlist/smart/${list.route}"

private fun artistRoute(id: String): String = "artist/${Uri.encode(id)}"
