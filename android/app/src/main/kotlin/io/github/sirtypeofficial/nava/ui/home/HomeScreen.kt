// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.HOME_WASH_ALPHA
import io.github.sirtypeofficial.nava.designsystem.LocalNavaSpacing
import io.github.sirtypeofficial.nava.designsystem.LocalNavaTokens
import io.github.sirtypeofficial.nava.library.FavoritesRepository
import io.github.sirtypeofficial.nava.library.Greeting
import io.github.sirtypeofficial.nava.library.HomeItem
import io.github.sirtypeofficial.nava.library.HomeRepository
import io.github.sirtypeofficial.nava.library.HomeShelfKind
import io.github.sirtypeofficial.nava.local.ShizukuAvailability
import io.github.sirtypeofficial.nava.local.platform.ShizukuAudioGate
import io.github.sirtypeofficial.nava.ENABLE_TELEGRAM_SIGN_IN
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.PinnedFolderRepository
import io.github.sirtypeofficial.nava.library.PlayStatsRepository
import io.github.sirtypeofficial.nava.library.PlaylistRepository
import io.github.sirtypeofficial.nava.library.folderShortcutUri
import io.github.sirtypeofficial.nava.library.manualShortcutId
import io.github.sirtypeofficial.nava.shortcuts.rememberPinShortcut
import io.github.sirtypeofficial.nava.ui.library.playPinnedFolder
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.access.AndroidDevicePermissions
import io.github.sirtypeofficial.nava.ui.access.AudioAccess
import io.github.sirtypeofficial.nava.ui.access.AudioAccessBanner
import io.github.sirtypeofficial.nava.startup.FirstFrameGate
import io.github.sirtypeofficial.nava.startup.NavaPerf
import io.github.sirtypeofficial.nava.ui.access.MusicSourceScanner
import io.github.sirtypeofficial.nava.ui.access.applicationSettingsIntent
import io.github.sirtypeofficial.nava.ui.access.audioAccess
import io.github.sirtypeofficial.nava.ui.access.audioPermission
import io.github.sirtypeofficial.nava.ui.access.findActivity
import io.github.sirtypeofficial.nava.ui.components.HomeSkeleton
import io.github.sirtypeofficial.nava.designsystem.LocalNavaMotion
import io.github.sirtypeofficial.nava.ui.components.StatusMessage
import io.github.sirtypeofficial.nava.ui.components.WithSnackbar
import io.github.sirtypeofficial.nava.ui.components.reducedMotion
import io.github.sirtypeofficial.nava.ui.player.rememberArtworkAccent
import io.github.sirtypeofficial.nava.ui.playlist.SmartList
import io.github.sirtypeofficial.nava.ui.shell.ApplyShellScroll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext
import androidx.compose.runtime.rememberCoroutineScope

@Composable
fun HomeRoute(
    onAlbum: (String) -> Unit,
    onPlaylist: (String) -> Unit,
    onSmartPlaylist: (SmartList) -> Unit,
    onTelegram: () -> Unit,
    onSettings: () -> Unit,
    onOpenSources: () -> Unit = {},
    onOpenPinned: (HomeItem.Folder) -> Unit = {},
) {
    val context = LocalContext.current
    val koin = remember { GlobalContext.get() }
    val scope = rememberCoroutineScope()
    val pins = remember { koin.get<PinnedFolderRepository>() }
    val viewModel = viewModel {
        HomeViewModel(
            home = koin.get<HomeRepository>(),
            librarySignals = combine(
                koin.get<LibraryRepository>().observeSummary(),
                pins.observe(),
            ) { summary, _ -> summary },
            playlistSignals = koin.get<PlaylistRepository>().observeAll(),
            favoriteSignals = koin.get<FavoritesRepository>().observe(),
            player = koin.get(),
            scanner = MusicSourceScanner(koin.get(), awaitColdStart = koin.get<FirstFrameGate>()::awaitDrawn),
            onLibraryReady = { NavaPerf.libraryReady() },
            permissions = AndroidDevicePermissions(context.applicationContext),
            ioDispatcher = koin.get<NavaDispatchers>().io,
            hideDuplicates = koin.get<SettingsRepository>().hideDuplicates,
            telegramPrompt = koin.get<SettingsRepository>().showTelegramSourcesPrompt,
            settings = koin.get<SettingsRepository>(),
            statsChanges = koin.get<PlayStatsRepository>().observeStats(),
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val shizuku by ShizukuAudioGate.availability.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var asked by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        asked = true
        viewModel.onPermissionResult(granted)
    }
    val requestAccess = {
        val activity = context.findActivity()
        val showRationale = activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(activity, audioPermission())
        if (audioAccess(false, asked, showRationale) == AudioAccess.PermanentlyDenied) {
            context.startActivity(context.applicationSettingsIntent())
        } else {
            launcher.launch(audioPermission())
        }
    }
    HomeScreen(
        state = state,
        onAlbum = onAlbum,
        onPlaylist = onPlaylist,
        onSmartPlaylist = onSmartPlaylist,
        onTelegram = onTelegram,
        onSettings = onSettings,
        onScan = viewModel::scan,
        onRetry = viewModel::refresh,
        onPlayTrack = viewModel::playTrack,
        onPlayMix = viewModel::playMix,
        onPlayResume = viewModel::playResume,
        shizuku = shizuku,
        onShizuku = onOpenSources,
        onPlayNext = viewModel::playNext,
        onAddToQueue = viewModel::addToQueue,
        onGrant = requestAccess,
        onOpenSources = {
            viewModel.dismissTelegramMusic()
            onOpenSources()
        },
        onDismissTelegram = viewModel::dismissTelegramMusic,
        onOpenPinned = onOpenPinned,
        onPlayPinned = { item, shuffle ->
            scope.launch {
                playPinnedFolder(
                    repository = koin.get(),
                    player = koin.get(),
                    settings = koin.get(),
                    key = item.folderKey,
                    kind = item.kind,
                    shuffle = shuffle,
                )
            }
        },
        onUnpinPinned = { item -> scope.launch { pins.unpin(item.folderKey) } },
        onReorderPinned = { keys -> scope.launch { pins.reorder(keys) } },
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onAlbum: (String) -> Unit,
    onPlaylist: (String) -> Unit,
    onSmartPlaylist: (SmartList) -> Unit,
    onTelegram: () -> Unit,
    onSettings: () -> Unit,
    onScan: () -> Unit,
    onRetry: () -> Unit,
    onPlayTrack: (String, String) -> Unit,
    onPlayMix: (String) -> Unit,
    onPlayResume: (String) -> Unit = {},
    shizuku: ShizukuAvailability = ShizukuAvailability.NotApplicable,
    onShizuku: () -> Unit = {},
    onPlayNext: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onGrant: () -> Unit,
    onOpenSources: () -> Unit = {},
    onDismissTelegram: () -> Unit = {},
    onOpenPinned: (HomeItem.Folder) -> Unit = {},
    onPlayPinned: (HomeItem.Folder, Boolean) -> Unit = { _, _ -> },
    onUnpinPinned: (HomeItem.Folder) -> Unit = {},
    onReorderPinned: (List<String>) -> Unit = {},
) {
    val reduced = reducedMotion()
    val tokens = LocalNavaTokens.current
    val spacing = LocalNavaSpacing.current
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    val accent = rememberArtworkAccent(state.accentAlbumId)
    val shownShelves = remember(state.shelves, state.playing) {
        state.shelves.filter { shelf ->
            shelf.kind != HomeShelfKind.ContinueListening ||
                continueListeningVisible(
                    state.playing,
                    shelf.items.filterIsInstance<HomeItem.Resume>().firstOrNull(),
                )
        }
    }
    val greeting = greetingLabel(state.greeting)
    val played = stringResource(R.string.snackbar_play_next)
    val queued = stringResource(R.string.snackbar_added_to_queue)
    WithSnackbar(Modifier.fillMaxSize()) { report ->
        val pinShortcut = rememberPinShortcut(report)
        Box(Modifier.fillMaxSize()) {
            if (accent != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(tokens.home.wash)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(accent).copy(alpha = HOME_WASH_ALPHA), Color.Transparent),
                            ),
                        ),
                )
            }
            Scaffold(
                modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = {
                            Text(greeting, style = MaterialTheme.typography.titleLarge)
                        },
                        actions = {
                            IconButton(onClick = onSettings) {
                                Icon(
                                    Icons.Filled.Settings,
                                    contentDescription = stringResource(R.string.nav_settings),
                                )
                            }
                        },
                        scrollBehavior = scroll,
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = tokens.colors.surface,
                        ),
                    )
                },
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding)) {
                if (state.needsPermission) {
                    AudioAccessBanner(onAllow = onGrant)
                }
                if (state.scanning) {
                    Text(
                        text = if (state.scannedSongs > 0) {
                            stringResource(R.string.library_scanning_songs, state.scannedSongs)
                        } else {
                            stringResource(R.string.library_scanning_start)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.xs),
                    )
                }
                if (state.showTelegramMusic) {
                    TelegramMusicCard(onOpen = onOpenSources, onDismiss = onDismissTelegram)
                }
                when {
                    state.loading && state.shelves.isEmpty() -> HomeSkeleton(
                        modifier = Modifier.weight(1f),
                    )
                    state.failed && state.shelves.isEmpty() -> StatusMessage(
                        title = stringResource(R.string.home_failed_title),
                        body = stringResource(R.string.home_failed_body),
                        icon = Icons.Filled.MusicNote,
                        modifier = Modifier.weight(1f),
                        action = stringResource(R.string.action_retry),
                        onAction = onRetry,
                    )
                    state.empty -> ScanOnboarding(
                        modifier = Modifier.weight(1f),
                        scanning = state.scanning,
                        scannedSongs = state.scannedSongs,
                        shizuku = shizuku,
                        onAllow = onGrant,
                        onScan = onScan,
                        onShizuku = onShizuku,
                        onTelegram = onTelegram,
                    )
                    else -> {
                    val listState = rememberLazyListState()
                    ApplyShellScroll(listState)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    ) {
                        itemsIndexed(shownShelves, key = { _, shelf -> shelf.key }, contentType = { _, _ -> "shelf" }) { index, shelf ->
                            ShelfEnter(index, reduced) {
                                HomeShelfBlock(
                                    shelf = shelf,
                                    reduced = reduced,
                                    onAlbum = onAlbum,
                                    onPlaylist = onPlaylist,
                                    onSmart = onSmartPlaylist,
                                    onPlayTrack = onPlayTrack,
                                    onPlayMix = onPlayMix,
                                    onPlayNext = { id ->
                                        report(played)
                                        onPlayNext(id)
                                    },
                                    onAddToQueue = { id ->
                                        report(queued)
                                        onAddToQueue(id)
                                    },
                                    onOpenFolder = onOpenPinned,
                                    onPlayFolder = onPlayPinned,
                                    onUnpinFolder = onUnpinPinned,
                                    onReorderFolders = onReorderPinned,
                                    onPlayResume = onPlayResume,
                                    onShortcutFolder = { item ->
                                        pinShortcut(
                                            manualShortcutId(item.folderKey),
                                            item.title,
                                            folderShortcutUri(item.folderKey),
                                            item.albumIds,
                                        )
                                    },
                                )
                            }
                        }
                    }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun ScanOnboarding(
    modifier: Modifier,
    scanning: Boolean,
    scannedSongs: Int,
    shizuku: ShizukuAvailability,
    onAllow: () -> Unit,
    onScan: () -> Unit,
    onShizuku: () -> Unit,
    onTelegram: () -> Unit = {},
) {
    val spacing = LocalNavaSpacing.current
    val title = stringResource(R.string.home_onboarding_title)
    val body = stringResource(R.string.home_onboarding_body)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(spacing.lg)
            .testTag("home_onboarding")
            .semantics { contentDescription = "$title. $body" },
    ) {
        Column(Modifier.padding(spacing.lg)) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = spacing.sm),
            )
            if (scanning) {
                Text(
                    text = if (scannedSongs > 0) {
                        stringResource(R.string.library_scanning_songs, scannedSongs)
                    } else {
                        stringResource(R.string.library_scanning_start)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = spacing.md),
                )
            }
            TextButton(
                onClick = onAllow,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = spacing.touch),
            ) { Text(stringResource(R.string.home_onboarding_allow)) }
            TextButton(
                onClick = onScan,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = spacing.touch),
            ) { Text(stringResource(R.string.home_action_scan)) }
            if (shizuku == ShizukuAvailability.NotInstalled ||
                shizuku == ShizukuAvailability.NotRunning ||
                shizuku == ShizukuAvailability.PermissionNeeded
            ) {
                TextButton(
                    onClick = onShizuku,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = spacing.touch)
                        .testTag("home_onboarding_shizuku"),
                ) { Text(stringResource(R.string.home_onboarding_shizuku)) }
            }
            // "Open Telegram" starts TDLib sign-in. Parked for 0.8.1+. Do not delete this button.
            if (ENABLE_TELEGRAM_SIGN_IN) {
                TextButton(
                    onClick = onTelegram,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = spacing.touch),
                ) { Text(stringResource(R.string.home_action_telegram)) }
            }
        }
    }
}

@Composable
private fun TelegramMusicCard(onOpen: () -> Unit, onDismiss: () -> Unit) {
    val spacing = LocalNavaSpacing.current
    val title = stringResource(R.string.home_telegram_music_title)
    val body = stringResource(R.string.home_telegram_music_body)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.lg, vertical = spacing.sm)
            .semantics {
                role = Role.Button
                contentDescription = "$title. $body"
            }
            .clickable(onClick = onOpen),
    ) {
        Column(Modifier.padding(spacing.lg)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = spacing.xs),
            )
            TextButton(
                onClick = onOpen,
                modifier = Modifier.heightIn(min = spacing.touch),
            ) { Text(stringResource(R.string.home_telegram_music_action)) }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = spacing.touch),
            ) { Text(stringResource(R.string.home_telegram_music_dismiss)) }
        }
    }
}

@Composable
private fun ShelfEnter(index: Int, reduced: Boolean, content: @Composable () -> Unit) {
    val motion = LocalNavaMotion.current
    var shown by remember { mutableStateOf(reduced) }
    LaunchedEffect(reduced) {
        if (reduced) {
            shown = true
        } else if (!shown) {
            delay(index.coerceAtMost(7) * motion.durationMs(motion.staggerMs).toLong())
            shown = true
        }
    }
    val enterMs = motion.durationMs(motion.mediumMs)
    val enter = fadeIn(tween(enterMs)) +
        slideInVertically(tween(enterMs)) { it / 5 }
    AnimatedVisibility(visible = shown, enter = enter) {
        content()
    }
}

@Composable
private fun greetingLabel(greeting: Greeting): String = when (greeting) {
    Greeting.Morning -> stringResource(R.string.home_greeting_morning)
    Greeting.Afternoon -> stringResource(R.string.home_greeting_afternoon)
    Greeting.Evening -> stringResource(R.string.home_greeting_evening)
    Greeting.Night -> stringResource(R.string.home_greeting_night)
}
