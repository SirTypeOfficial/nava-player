// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.sirtypeofficial.nava.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.provider.DocumentsContract
import io.github.sirtypeofficial.nava.BuildConfig
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.library.PlayStatsRepository
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.player.platform.EqualizerStatus
import io.github.sirtypeofficial.nava.player.platform.EqualizerSupport
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.resolvedEqualizerCatalog
import io.github.sirtypeofficial.nava.local.TelegramDownloadLocations
import io.github.sirtypeofficial.nava.settings.relativeFolderFromDocumentId
import io.github.sirtypeofficial.nava.ui.access.MusicSourceScanner
import kotlinx.coroutines.flow.combine
import io.github.sirtypeofficial.nava.designsystem.ThemeAccentSwatches
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.ThemePreset
import io.github.sirtypeofficial.nava.designsystem.ThemeSource
import io.github.sirtypeofficial.nava.designsystem.buildColorScheme
import io.github.sirtypeofficial.nava.telegram.AuthState
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import org.koin.core.context.GlobalContext

@Composable
fun SettingsRoute(onTelegram: () -> Unit = {}) {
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
    val viewModel = viewModel {
        SettingsViewModel(
            settings = koin.get(),
            repository = koin.get(),
            crashReportsAvailable = koin.get<CrashReporter>().isAvailable,
            telegramAuth = koin.get<TelegramClient>().authState,
            scanner = MusicSourceScanner(koin.get()),
            playStats = koin.get<PlayStatsRepository>(),
            equalizer = equalizer,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        onHideDuplicates = viewModel::setHideDuplicates,
        onThemeMode = viewModel::setThemeMode,
        onAmoled = viewModel::setAmoled,
        onThemeSource = viewModel::setThemeSource,
        onArtworkColors = viewModel::setArtworkColors,
        onCrashReports = viewModel::setCrashReportsEnabled,
        onNextUp = viewModel::setNextUpRule,
        onTelegram = onTelegram,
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
        onMinDuration = viewModel::setMinDuration,
        onAddInclude = viewModel::addIncludeFolder,
        onRemoveInclude = viewModel::removeIncludeFolder,
        onAddExclude = viewModel::addExcludeFolder,
        onRemoveExclude = viewModel::removeExcludeFolder,
        onPauseOnNoisy = viewModel::setPauseOnBecomingNoisy,
        onClearSearch = viewModel::clearSearchHistory,
        onClearPlays = viewModel::clearPlayHistory,
        versionName = BuildConfig.VERSION_NAME,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onHideDuplicates: (Boolean) -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onAmoled: (Boolean) -> Unit,
    onThemeSource: (ThemeSource) -> Unit,
    onArtworkColors: (Boolean) -> Unit,
    onCrashReports: (Boolean) -> Unit,
    onNextUp: (NextUpRule) -> Unit,
    onTelegram: () -> Unit = {},
    onReplayGain: (io.github.sirtypeofficial.nava.settings.ReplayGainMode) -> Unit,
    onNormalizeUntagged: (Boolean) -> Unit,
    onPreamp: (Float) -> Unit,
    onPreventClipping: (Boolean) -> Unit,
    onEqualizerEnabled: (Boolean) -> Unit,
    onEqualizerPreset: (Int) -> Unit,
    onEqualizerBand: (Int, Int) -> Unit,
    onSkipSilence: (Boolean) -> Unit,
    onSpeed: (Float) -> Unit,
    onPitch: (Float) -> Unit,
    onCrossfade: (Int) -> Unit,
    onMinDuration: (io.github.sirtypeofficial.nava.settings.MinTrackDuration) -> Unit,
    onAddInclude: (String) -> Unit,
    onRemoveInclude: (String) -> Unit,
    onAddExclude: (String) -> Unit,
    onRemoveExclude: (String) -> Unit,
    onPauseOnNoisy: (Boolean) -> Unit,
    onClearSearch: () -> Unit,
    onClearPlays: () -> Unit,
    versionName: String,
    dynamicColorAvailable: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
) {
    val includeTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val folder = uri?.let { relativeFolderFromDocumentId(DocumentsContract.getTreeDocumentId(it)) }
        if (folder != null) onAddInclude(folder)
    }
    val excludeTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val folder = uri?.let { relativeFolderFromDocumentId(DocumentsContract.getTreeDocumentId(it)) }
        if (folder != null) onAddExclude(folder)
    }
    val context = LocalContext.current
    val telegramTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val folder = uri?.let { relativeFolderFromDocumentId(DocumentsContract.getTreeDocumentId(it)) }
        if (folder != null) onAddInclude(folder)
    }
    val darkPossible = state.themeMode == ThemeMode.Dark ||
        (state.themeMode == ThemeMode.System && isSystemInDarkTheme())
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.nav_settings)) })
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = NavaSpacing.lg),
        ) {
            SectionTitle(stringResource(R.string.settings_telegram))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NavaSpacing.touch)
                    .clickable(role = Role.Button, onClick = onTelegram)
                    .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
            ) {
                Text(text = stringResource(R.string.settings_telegram), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = telegramStatus(state.telegram),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AudioSettingsSection(
                audio = state.audio,
                equalizer = state.equalizer,
                onReplayGain = onReplayGain,
                onNormalizeUntagged = onNormalizeUntagged,
                onPreamp = onPreamp,
                onPreventClipping = onPreventClipping,
                onEqualizerEnabled = onEqualizerEnabled,
                onEqualizerPreset = onEqualizerPreset,
                onEqualizerBand = onEqualizerBand,
                onSkipSilence = onSkipSilence,
                onSpeed = onSpeed,
                onPitch = onPitch,
                onCrossfade = onCrossfade,
            )
            SectionTitle(stringResource(R.string.settings_library))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NavaSpacing.touch)
                    .clickable(role = Role.Button) {
                        telegramTree.launch(telegramDownloadsInitialUri())
                    }
                    .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.settings_find_telegram_downloads),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stringResource(R.string.settings_find_telegram_downloads_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SettingSwitch(
                title = stringResource(R.string.settings_hide_duplicates),
                body = stringResource(R.string.settings_hide_duplicates_body),
                checked = state.hideDuplicates,
                onCheckedChange = onHideDuplicates,
            )
            if (state.duplicateGroups > 0) {
                Text(
                    text = stringResource(R.string.settings_duplicate_groups, state.duplicateGroups),
                    modifier = Modifier.padding(horizontal = NavaSpacing.lg),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LibraryScanSection(
                scan = state.libraryScan,
                knownFolders = state.knownFolders,
                onMinDuration = onMinDuration,
                onAddInclude = onAddInclude,
                onRemoveInclude = onRemoveInclude,
                onAddExclude = onAddExclude,
                onRemoveExclude = onRemoveExclude,
                onPickInclude = { includeTree.launch(null) },
                onPickExclude = { excludeTree.launch(null) },
            )
            SectionTitle(stringResource(R.string.settings_playback))
            Text(
                text = stringResource(R.string.settings_next_up),
                modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            NextUpRule.entries.forEach { rule ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = NavaSpacing.touch)
                        .clickable { onNextUp(rule) }
                        .padding(horizontal = NavaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = state.nextUpRule == rule,
                        onClick = { onNextUp(rule) },
                    )
                    Text(text = stringResource(rule.label()), style = MaterialTheme.typography.bodyLarge)
                }
            }
            PlaybackExtraSection(
                pauseOnNoisy = state.pauseOnBecomingNoisy,
                onPauseOnNoisy = onPauseOnNoisy,
            )
            SectionTitle(stringResource(R.string.settings_appearance))
            Text(
                text = stringResource(R.string.settings_theme_mode),
                modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.xs),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NavaSpacing.lg),
            ) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = state.themeMode == mode,
                        onClick = { onThemeMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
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
                onCheckedChange = onAmoled,
                enabled = darkPossible,
            )
            if (dynamicColorAvailable) {
                SettingSwitch(
                    title = stringResource(R.string.settings_dynamic),
                    body = stringResource(R.string.settings_dynamic_body),
                    checked = state.themeSource is ThemeSource.Dynamic,
                    onCheckedChange = { enabled ->
                        onThemeSource(
                            if (enabled) {
                                ThemeSource.Dynamic
                            } else {
                                ThemeSource.Preset(state.rememberedPresetId)
                            },
                        )
                    },
                )
            }
            SectionTitle(stringResource(R.string.settings_presets))
            Row(
                modifier = Modifier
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
                        onClick = { onThemeSource(ThemeSource.Preset(preset.id)) },
                        label = { Text(stringResource(preset.label())) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(NavaSpacing.md)
                                    .clip(CircleShape)
                                    .background(swatch),
                            )
                        },
                        modifier = Modifier
                            .padding(end = NavaSpacing.sm)
                            .heightIn(min = NavaSpacing.touch),
                    )
                }
            }
            SectionTitle(stringResource(R.string.settings_accent))
            Row(
                modifier = Modifier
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
                                onClick = { onThemeSource(ThemeSource.Accent(argb)) },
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
            SettingSwitch(
                title = stringResource(R.string.settings_artwork_colors),
                body = stringResource(R.string.settings_artwork_colors_body),
                checked = state.artworkColors,
                onCheckedChange = onArtworkColors,
            )
            SectionTitle(stringResource(R.string.settings_privacy))
            if (state.crashReportsAvailable) {
                SettingSwitch(
                    title = stringResource(R.string.settings_crash_reports),
                    body = stringResource(R.string.settings_crash_reports_body),
                    checked = state.crashReportsEnabled,
                    onCheckedChange = onCrashReports,
                )
            }
            PrivacyExtraSection(onClearSearch = onClearSearch, onClearPlays = onClearPlays)
            AboutSection(versionName = versionName)
        }
    }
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
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
internal fun SettingSwitch(
    title: String,
    body: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .padding(horizontal = NavaSpacing.lg, vertical = NavaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val stateLabel = stringResource(if (checked) R.string.state_on else R.string.state_off)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.semantics {
                contentDescription = title
                stateDescription = stateLabel
            },
        )
    }
}

private fun NextUpRule.label(): Int = when (this) {
    NextUpRule.SameContext -> R.string.next_up_same_context
    NextUpRule.SameFolder -> R.string.next_up_same_folder
    NextUpRule.SameAlbum -> R.string.next_up_same_album
    NextUpRule.FileNameOrder -> R.string.next_up_file_name
    NextUpRule.WholeLibrary -> R.string.next_up_whole_library
}

private fun ThemeMode.label(): Int = when (this) {
    ThemeMode.System -> R.string.settings_theme_system
    ThemeMode.Light -> R.string.settings_theme_light
    ThemeMode.Dark -> R.string.settings_theme_dark
}

internal fun telegramDownloadsInitialUri(): Uri = DocumentsContract.buildDocumentUri(
    "com.android.externalstorage.documents",
    TelegramDownloadLocations.OFFICIAL_TREE_DOCUMENT_ID,
)

private fun ThemePreset.label(): Int = when (this) {
    ThemePreset.Nava -> R.string.theme_preset_nava
    ThemePreset.Ink -> R.string.theme_preset_ink
    ThemePreset.Ocean -> R.string.theme_preset_ocean
    ThemePreset.Forest -> R.string.theme_preset_forest
    ThemePreset.Sunset -> R.string.theme_preset_sunset
    ThemePreset.Rose -> R.string.theme_preset_rose
    ThemePreset.Lavender -> R.string.theme_preset_lavender
}
