// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sirtypeofficial.nava.BuildConfig
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.designsystem.ThemeAccentSwatches
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.ThemePreset
import io.github.sirtypeofficial.nava.designsystem.ThemeSource
import io.github.sirtypeofficial.nava.designsystem.buildColorScheme
import io.github.sirtypeofficial.nava.library.PlayStatsRepository
import io.github.sirtypeofficial.nava.local.TelegramDownloadLocations
import io.github.sirtypeofficial.nava.local.platform.ShizukuAudioGate
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.player.platform.EqualizerStatus
import io.github.sirtypeofficial.nava.player.platform.EqualizerSupport
import io.github.sirtypeofficial.nava.settings.ReduceMotionMode
import io.github.sirtypeofficial.nava.settings.RowSwipeAction
import io.github.sirtypeofficial.nava.settings.RowSwipeSettings
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.relativeFolderFromDocumentId
import io.github.sirtypeofficial.nava.settings.resolvedEqualizerCatalog
import io.github.sirtypeofficial.nava.telegram.AuthState
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import io.github.sirtypeofficial.nava.ui.access.MusicSourceScanner
import kotlinx.coroutines.flow.combine
import org.koin.core.context.GlobalContext

enum class SettingsDestination {
    Playback,
    Library,
    Folders,
    ScanReport,
    Sources,
    Appearance,
    Privacy,
    About,
    ;

    val route: String
        get() = when (this) {
            Playback -> "settings/playback"
            Library -> "settings/library"
            Folders -> "settings/folders"
            ScanReport -> "settings/library/report"
            Sources -> "settings/sources"
            Appearance -> "settings/appearance"
            Privacy -> "settings/privacy"
            About -> "settings/about"
        }
}

@Composable
fun settingsViewModel(owner: ViewModelStoreOwner): SettingsViewModel {
    val koin = remember { GlobalContext.get() }
    val status = remember { koin.get<EqualizerStatus>() }
    val storedCatalog = remember { koin.get<SettingsRepository>().equalizerCatalog }
    val equalizer = remember(status, storedCatalog) {
        combine(
            combine(
                status.support,
                status.presets,
                status.bandCount,
                status.levelMin,
                status.levelMax,
            ) { support, presets, bands, min, max ->
                EqualizerUi(support, presets, bands, min, max)
            },
            storedCatalog,
        ) { live, stored ->
            if (live.support != EqualizerSupport.Unknown) {
                live
            } else {
                val cached = resolvedEqualizerCatalog(stored, null)
                if (cached == null) {
                    live
                } else {
                    EqualizerUi(
                        support = EqualizerSupport.Ready,
                        presets = cached.presets,
                        bandCount = cached.bandCount,
                        levelMin = cached.levelMin,
                        levelMax = cached.levelMax,
                    )
                }
            }
        }
    }
    return viewModel(viewModelStoreOwner = owner) {
        SettingsViewModel(
            settings = koin.get(),
            repository = koin.get(),
            crashReportsAvailable = koin.get<CrashReporter>().isAvailable,
            telegramAuth = koin.get<TelegramClient>().authState,
            scanner = MusicSourceScanner(koin.get()),
            playStats = koin.get<PlayStatsRepository>(),
            equalizer = equalizer,
            shizukuAvailability = ShizukuAudioGate.availability,
        )
    }
}

@Composable
fun SettingsRootRoute(
    viewModel: SettingsViewModel,
    onOpen: (SettingsDestination) -> Unit,
    onTelegram: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val version = BuildConfig.VERSION_NAME
    val anchor = LocalSettingsAnchor.current
    var query by remember { mutableStateOf("") }
    val hits = remember(query) { settingsSearchHits(query) }
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.nav_settings)) })
        SettingsSearchField(
            query = query,
            onQuery = { query = it },
            modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        )
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = NavaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NavaSpacing.xs),
        ) {
            if (query.isBlank()) {
                SettingsSectionCard(
                    icon = Icons.Filled.PlayArrow,
                    title = stringResource(R.string.settings_playback),
                    summary = stringResource(state.nextUpRule.label()),
                    iconBackground = scheme.primary,
                    iconTint = scheme.onPrimary,
                    onClick = { onOpen(SettingsDestination.Playback) },
                    tag = "settings-card-playback",
                )
                SettingsSectionCard(
                    icon = Icons.Filled.Folder,
                    title = stringResource(R.string.settings_library_and_folders),
                    summary = stringResource(R.string.settings_folders_summary, state.knownFolders.size),
                    iconBackground = scheme.tertiary,
                    iconTint = scheme.onTertiary,
                    onClick = { onOpen(SettingsDestination.Library) },
                    tag = "settings-card-library",
                )
                SettingsSectionCard(
                    icon = Icons.Filled.Palette,
                    title = stringResource(R.string.settings_appearance),
                    summary = appearanceSummary(state),
                    iconBackground = scheme.secondary,
                    iconTint = scheme.onSecondary,
                    onClick = { onOpen(SettingsDestination.Appearance) },
                    tag = "settings-card-appearance",
                )
                SettingsSectionCard(
                    icon = Icons.Filled.Folder,
                    title = stringResource(R.string.settings_sources),
                    summary = stringResource(R.string.settings_sources_summary),
                    iconBackground = scheme.primaryContainer,
                    iconTint = scheme.onPrimaryContainer,
                    onClick = { onOpen(SettingsDestination.Sources) },
                    tag = "settings-card-sources",
                )
                SettingsSectionCard(
                    icon = Icons.Filled.Forum,
                    title = stringResource(R.string.settings_telegram),
                    summary = telegramStatus(state.telegram),
                    iconBackground = scheme.tertiaryContainer,
                    iconTint = scheme.onTertiaryContainer,
                    onClick = onTelegram,
                    tag = "settings-card-telegram",
                )
                SettingsSectionCard(
                    icon = Icons.Filled.Shield,
                    title = stringResource(R.string.settings_privacy),
                    summary = privacySummary(state),
                    iconBackground = scheme.error,
                    iconTint = scheme.onError,
                    onClick = { onOpen(SettingsDestination.Privacy) },
                    tag = "settings-card-privacy",
                )
                SettingsSectionCard(
                    icon = Icons.Filled.Info,
                    title = stringResource(R.string.settings_about),
                    summary = stringResource(R.string.settings_version, version),
                    iconBackground = scheme.secondaryContainer,
                    iconTint = scheme.onSecondaryContainer,
                    onClick = { onOpen(SettingsDestination.About) },
                    tag = "settings-card-about",
                )
            } else if (hits.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_search_empty),
                    modifier = Modifier.padding(NavaSpacing.lg),
                    style = MaterialTheme.typography.bodyLarge,
                )
            } else {
                hits.forEach { entry ->
                    Text(
                        text = stringResource(entry.title),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = NavaSpacing.touch)
                            .clickable(role = Role.Button) {
                                anchor.highlight = entry.id
                                when (val target = entry.target) {
                                    is SettingsSearchTarget.Screen -> onOpen(target.destination)
                                    SettingsSearchTarget.Telegram -> onTelegram()
                                }
                            }
                            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsDestinationRoute(
    destination: SettingsDestination,
    onBack: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenHidden: () -> Unit,
    onOpenScanReport: () -> Unit,
    viewModel: SettingsViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (destination) {
        SettingsDestination.Playback -> PlaybackSettingsPage(state, onBack, viewModel)
        SettingsDestination.Library -> LibrarySettingsPage(state, onBack, onOpenFolders, onOpenScanReport, viewModel)
        SettingsDestination.Folders -> MusicFoldersRoute(state, onBack, onOpenHidden, viewModel)
        SettingsDestination.ScanReport -> ScanReportRoute(onBack)
        SettingsDestination.Sources -> SourcesSettingsRoute(
            state = state,
            onBack = onBack,
            onRescan = viewModel::rescan,
            onGrantFolder = { folder -> viewModel.setFolderInclusion(folder, FolderInclusion.Included) },
        )
        SettingsDestination.Appearance -> AppearanceSettingsPage(state, onBack, viewModel)
        SettingsDestination.Privacy -> PrivacySettingsPage(state, onBack, viewModel)
        SettingsDestination.About -> AboutSettingsPage(onBack)
    }
}

@Composable
private fun PlaybackSettingsPage(state: SettingsUiState, onBack: () -> Unit, viewModel: SettingsViewModel) {
    SettingsPage(title = stringResource(R.string.settings_playback), onBack = onBack) {
        SectionTitle(stringResource(R.string.settings_next_up))
        Column(Modifier.settingsAnchor("next_up")) {
        NextUpRule.entries.forEach { rule ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NavaSpacing.touch)
                    .clickable { viewModel.setNextUpRule(rule) }
                    .padding(horizontal = NavaSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = state.nextUpRule == rule,
                    onClick = { viewModel.setNextUpRule(rule) },
                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary),
                )
                Text(text = stringResource(rule.label()), style = MaterialTheme.typography.bodyLarge)
            }
        }
        }
        SwipeActionsSection(state.rowSwipe, viewModel::setSwipeTowardEnd, viewModel::setSwipeTowardStart)
        LyricsSourceSection(
            source = state.lyricsSource,
            onSelect = viewModel::setLyricsSource,
        )
        PlaybackExtraSection(
            pauseOnNoisy = state.pauseOnBecomingNoisy,
            onPauseOnNoisy = viewModel::setPauseOnBecomingNoisy,
        )
        AudioSettingsSection(
            audio = state.audio,
            equalizer = state.equalizer,
            onReplayGain = viewModel::setReplayGain,
            onNormalizeUntagged = viewModel::setNormalizeUntagged,
            onPreamp = viewModel::setPreamp,
            onPreventClipping = viewModel::setPreventClipping,
            onEqualizerEnabled = viewModel::setEqualizerEnabled,
            onEqualizerPreset = viewModel::setEqualizerPreset,
            onEqualizerBand = viewModel::setEqualizerBand,
            onSkipSilence = viewModel::setSkipSilence,
            onSpeed = viewModel::setSpeed,
            onPitch = viewModel::setPitch,
            onCrossfade = viewModel::setCrossfadeSeconds,
        )
    }
}

@Composable
private fun LibrarySettingsPage(
    state: SettingsUiState,
    onBack: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenScanReport: () -> Unit,
    viewModel: SettingsViewModel,
) {
    SettingsPage(
        title = stringResource(R.string.settings_library_and_folders),
        onBack = onBack,
        scanning = state.scanning,
    ) {
        SectionTitle(stringResource(R.string.settings_library))
        SettingSwitch(
            title = stringResource(R.string.settings_hide_duplicates),
            body = stringResource(R.string.settings_hide_duplicates_body),
            checked = state.hideDuplicates,
            onCheckedChange = viewModel::setHideDuplicates,
            anchor = "hide_duplicates",
        )
        if (state.duplicateGroups > 0) {
            Text(
                text = stringResource(R.string.settings_duplicate_groups, state.duplicateGroups),
                modifier = Modifier.padding(horizontal = NavaSpacing.lg),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        MinDurationSetting(scan = state.libraryScan, onMinDuration = viewModel::setMinDuration)
        var found by remember { mutableStateOf<Int?>(null) }
        androidx.compose.runtime.LaunchedEffect(viewModel) {
            viewModel.foundSongs.collect { found = it }
        }
        SettingsCategoryRow(
            icon = Icons.Filled.Folder,
            title = stringResource(R.string.library_rescan),
            summary = when {
                state.scanning -> stringResource(R.string.library_scanning_start)
                found != null -> stringResource(R.string.library_scan_found, found ?: 0)
                else -> ""
            },
            onClick = viewModel::rescan,
            showDivider = true,
            anchor = "rescan",
        )
        if (state.scanning) {
            androidx.compose.material3.TextButton(
                onClick = viewModel::cancelScan,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NavaSpacing.touch)
                    .padding(horizontal = NavaSpacing.lg),
            ) {
                Text(stringResource(R.string.library_scan_cancel))
            }
        }
        SettingsCategoryRow(
            icon = Icons.Filled.Folder,
            title = stringResource(R.string.settings_scan_report),
            summary = stringResource(R.string.settings_scan_report_summary),
            onClick = onOpenScanReport,
            showDivider = true,
            anchor = "scan_report",
        )
        SectionTitle(stringResource(R.string.settings_music_folders))
        SettingsCategoryRow(
            icon = Icons.Filled.Folder,
            title = stringResource(R.string.settings_music_folders),
            summary = stringResource(R.string.settings_folders_summary, state.knownFolders.size),
            onClick = onOpenFolders,
            showDivider = false,
            anchor = "music_folders",
        )
    }
}

@Composable
private fun MusicFoldersRoute(
    state: SettingsUiState,
    onBack: () -> Unit,
    onOpenHidden: () -> Unit,
    viewModel: SettingsViewModel,
) {
    val context = LocalContext.current
    val koin = remember { GlobalContext.get() }
    val hiddenModel = androidx.lifecycle.viewmodel.compose.viewModel {
        HiddenItemsViewModel(koin.get<LibraryRepository>())
    }
    val hidden by hiddenModel.items.collectAsStateWithLifecycle()
    val addFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        persistTree(context, uri)
        val folder = uri?.let { relativeFolderFromDocumentId(DocumentsContract.getTreeDocumentId(it)) }
        if (folder != null) viewModel.setFolderInclusion(folder, FolderInclusion.Included)
    }
    val telegramTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        persistTree(context, uri)
        val folder = uri?.let { relativeFolderFromDocumentId(DocumentsContract.getTreeDocumentId(it)) }
        if (folder != null) viewModel.setFolderInclusion(folder, FolderInclusion.Included)
    }
    MusicFoldersScreen(
        state = state,
        onBack = onBack,
        onGrantTelegram = { telegramTree.launch(telegramDownloadsInitialUri()) },
        onAddFolder = { addFolder.launch(null) },
        onCycle = { path, current -> viewModel.setFolderInclusion(path, cycleFolderInclusion(current)) },
        hiddenCount = hidden.size,
        onOpenHidden = onOpenHidden,
    )
}

@Composable
private fun AppearanceSettingsPage(state: SettingsUiState, onBack: () -> Unit, viewModel: SettingsViewModel) {
    val dynamicColorAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val darkPossible = state.themeMode == ThemeMode.Dark ||
        (state.themeMode == ThemeMode.System && isSystemInDarkTheme())
    SettingsPage(title = stringResource(R.string.settings_appearance), onBack = onBack) {
        SectionTitle(stringResource(R.string.settings_theme_mode))
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .settingsAnchor("theme_mode")
                .fillMaxWidth()
                .padding(horizontal = NavaSpacing.lg),
        ) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = state.themeMode == mode,
                    onClick = { viewModel.setThemeMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primary,
                        activeContentColor = MaterialTheme.colorScheme.onPrimary,
                        activeBorderColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.heightIn(min = NavaSpacing.touch),
                ) {
                    Text(stringResource(mode.label()))
                }
            }
        }
        SettingSwitch(
            title = stringResource(R.string.settings_amoled),
            body = stringResource(R.string.settings_amoled_body),
            checked = state.amoled,
            onCheckedChange = viewModel::setAmoled,
            enabled = darkPossible,
            anchor = "amoled",
        )
        SectionTitle(stringResource(R.string.settings_presets))
        Row(
            modifier = Modifier
                .settingsAnchor("presets")
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = NavaSpacing.lg),
        ) {
            val selectedPreset = (state.themeSource as? ThemeSource.Preset)?.id
            ThemePreset.entries.forEach { preset ->
                val swatch = buildColorScheme(
                    ThemeSource.Preset(preset.id),
                    dark = false,
                    amoled = false,
                ).primary
                FilterChip(
                    selected = selectedPreset == preset.id,
                    onClick = { viewModel.setThemeSource(ThemeSource.Preset(preset.id)) },
                    label = { Text(stringResource(preset.label())) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(NavaSpacing.md)
                                .clip(CircleShape)
                                .background(swatch),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .padding(end = NavaSpacing.sm)
                        .heightIn(min = NavaSpacing.touch),
                )
            }
        }
        SectionTitle(stringResource(R.string.settings_accent))
        Row(
            modifier = Modifier
                .settingsAnchor("accent")
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = NavaSpacing.lg),
        ) {
            val selectedAccent = (state.themeSource as? ThemeSource.Accent)?.argb
            ThemeAccentSwatches.forEachIndexed { index, argb ->
                val swatch = buildColorScheme(ThemeSource.Accent(argb), dark = false, amoled = false).primary
                val description = stringResource(R.string.settings_accent_swatch, index + 1)
                val selected = selectedAccent == argb
                Box(
                    modifier = Modifier
                        .padding(end = NavaSpacing.sm)
                        .size(NavaSpacing.touch)
                        .selectable(
                            selected = selected,
                            onClick = { viewModel.setThemeSource(ThemeSource.Accent(argb)) },
                            role = Role.RadioButton,
                        )
                        .semantics { contentDescription = description }
                        .padding(NavaSpacing.xs)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                            shape = CircleShape,
                        )
                        .padding(NavaSpacing.xs)
                        .clip(CircleShape)
                        .background(swatch),
                )
            }
        }
        if (dynamicColorAvailable) {
            SettingSwitch(
                title = stringResource(R.string.settings_dynamic),
                body = stringResource(R.string.settings_dynamic_body),
                checked = state.themeSource is ThemeSource.Dynamic,
                anchor = "dynamic",
                onCheckedChange = { enabled ->
                    viewModel.setThemeSource(
                        if (enabled) {
                            ThemeSource.Dynamic
                        } else {
                            ThemeSource.Preset(state.rememberedPresetId)
                        },
                    )
                },
            )
        }
        SettingSwitch(
            title = stringResource(R.string.settings_artwork_colors),
            body = stringResource(R.string.settings_artwork_colors_body),
            checked = state.artworkColors,
            onCheckedChange = viewModel::setArtworkColors,
            anchor = "artwork_colors",
        )
        LabeledSlider(
            title = stringResource(R.string.settings_artwork_blur),
            value = state.artworkBlur,
            range = 0f..1f,
            steps = 0,
            description = stringResource(R.string.settings_artwork_blur_body),
            onChange = viewModel::setArtworkBlur,
            anchor = "artwork_blur",
        )
        SectionTitle(stringResource(R.string.settings_reduce_motion))
        Text(
            text = stringResource(R.string.settings_reduce_motion_body),
            modifier = Modifier.padding(horizontal = NavaSpacing.lg),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val reduceMotionDescription = stringResource(R.string.settings_reduce_motion)
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .settingsAnchor("reduce_motion")
                .padding(horizontal = NavaSpacing.lg)
                .semantics { contentDescription = reduceMotionDescription },
        ) {
            ReduceMotionMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = state.reduceMotion == mode,
                    onClick = { viewModel.setReduceMotion(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = ReduceMotionMode.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primary,
                        activeContentColor = MaterialTheme.colorScheme.onPrimary,
                        activeBorderColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.heightIn(min = NavaSpacing.touch),
                ) {
                    Text(
                        text = stringResource(mode.label()),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacySettingsPage(state: SettingsUiState, onBack: () -> Unit, viewModel: SettingsViewModel) {
    SettingsPage(title = stringResource(R.string.settings_privacy), onBack = onBack) {
        if (state.crashReportsAvailable) {
            SettingSwitch(
                title = stringResource(R.string.settings_crash_reports),
                body = stringResource(R.string.settings_crash_reports_body),
                checked = state.crashReportsEnabled,
                onCheckedChange = viewModel::setCrashReportsEnabled,
                anchor = "crash_reports",
            )
        }
        PrivacyExtraSection(
            onClearSearch = viewModel::clearSearchHistory,
            onClearPlays = viewModel::clearPlayHistory,
        )
        PrivacyPolicyBlock()
    }
}

@Composable
private fun AboutSettingsPage(onBack: () -> Unit) {
    SettingsPage(title = stringResource(R.string.settings_about), onBack = onBack) {
        AboutSection(versionName = BuildConfig.VERSION_NAME)
    }
}

@Composable
internal fun SettingsPage(
    title: String,
    onBack: () -> Unit,
    scanning: Boolean = false,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            },
        )
        if (scanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = NavaSpacing.lg),
        ) {
            content()
        }
    }
}

@Composable
private fun appearanceSummary(state: SettingsUiState): String {
    val mode = stringResource(state.themeMode.label())
    val look = when (val source = state.themeSource) {
        ThemeSource.Dynamic -> stringResource(R.string.settings_dynamic)
        is ThemeSource.Preset -> stringResource(ThemePreset.fromId(source.id).label())
        is ThemeSource.Accent -> stringResource(R.string.settings_accent)
    }
    return stringResource(R.string.settings_appearance_summary, mode, look)
}

@Composable
private fun privacySummary(state: SettingsUiState): String = if (state.crashReportsAvailable) {
    val value = stringResource(if (state.crashReportsEnabled) R.string.a11y_state_on else R.string.a11y_state_off)
    stringResource(R.string.settings_crash_summary, value)
} else {
    stringResource(R.string.settings_privacy_summary)
}

@Composable
private fun telegramStatus(auth: AuthState): String = when (auth) {
    AuthState.Unavailable -> stringResource(R.string.settings_telegram_unavailable)
    AuthState.Ready -> stringResource(R.string.settings_telegram_connected)
    AuthState.LoggingOut -> stringResource(R.string.settings_telegram_signing_out)
    is AuthState.Error -> stringResource(R.string.err_auth_unknown)
    AuthState.NeedsCredentials, AuthState.Closed -> stringResource(R.string.settings_telegram_signed_out)
    AuthState.WaitPhone, is AuthState.WaitCode, is AuthState.WaitPassword -> stringResource(R.string.settings_telegram_sign_in)
}

@Composable
private fun SwipeActionsSection(
    settings: RowSwipeSettings,
    onEnd: (RowSwipeAction) -> Unit,
    onStart: (RowSwipeAction) -> Unit,
) {
    SectionTitle(stringResource(R.string.settings_swipe_actions))
    val options = RowSwipeAction.entries.map { action -> action to stringResource(action.label()) }
    SettingSegments(
        title = stringResource(R.string.settings_swipe_toward_end),
        options = options,
        selected = settings.towardEnd,
        onSelect = onEnd,
        anchor = "swipe_end",
    )
    SettingSegments(
        title = stringResource(R.string.settings_swipe_toward_start),
        options = options,
        selected = settings.towardStart,
        onSelect = onStart,
        anchor = "swipe_start",
    )
}

private fun RowSwipeAction.label(): Int = when (this) {
    RowSwipeAction.None -> R.string.settings_swipe_none
    RowSwipeAction.Like -> R.string.settings_swipe_like
    RowSwipeAction.AddToQueue -> R.string.settings_swipe_queue
    RowSwipeAction.PlayNext -> R.string.settings_swipe_next
    RowSwipeAction.Hide -> R.string.settings_swipe_hide
}

private fun NextUpRule.label(): Int = when (this) {
    NextUpRule.SameContext -> R.string.next_up_same_context
    NextUpRule.SameFolder -> R.string.next_up_same_folder
    NextUpRule.SameAlbum -> R.string.next_up_same_album
    NextUpRule.FileNameOrder -> R.string.next_up_file_name
    NextUpRule.WholeLibrary -> R.string.next_up_whole_library
}

private fun ReduceMotionMode.label(): Int = when (this) {
    ReduceMotionMode.FollowSystem -> R.string.settings_reduce_motion_system
    ReduceMotionMode.On -> R.string.settings_reduce_motion_on
    ReduceMotionMode.Off -> R.string.settings_reduce_motion_off
}

private fun ThemeMode.label(): Int = when (this) {
    ThemeMode.System -> R.string.settings_theme_system
    ThemeMode.Light -> R.string.settings_theme_light
    ThemeMode.Dark -> R.string.settings_theme_dark
}

private fun ThemePreset.label(): Int = when (this) {
    ThemePreset.Nava -> R.string.theme_preset_nava
    ThemePreset.Ink -> R.string.theme_preset_ink
    ThemePreset.Ocean -> R.string.theme_preset_ocean
    ThemePreset.Forest -> R.string.theme_preset_forest
    ThemePreset.Sunset -> R.string.theme_preset_sunset
    ThemePreset.Rose -> R.string.theme_preset_rose
    ThemePreset.Lavender -> R.string.theme_preset_lavender
}

internal fun telegramDownloadsInitialUri(): Uri = DocumentsContract.buildDocumentUri(
    "com.android.externalstorage.documents",
    TelegramDownloadLocations.OFFICIAL_TREE_DOCUMENT_ID,
)

private fun persistTree(context: Context, uri: Uri?) {
    if (uri == null) return
    runCatching {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
