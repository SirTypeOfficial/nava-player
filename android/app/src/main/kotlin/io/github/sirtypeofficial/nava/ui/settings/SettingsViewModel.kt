// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.ThemePreset
import io.github.sirtypeofficial.nava.designsystem.ThemeSource
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.telegram.AuthState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val hideDuplicates: Boolean = false,
    val duplicateGroups: Int = 0,
    val themeMode: ThemeMode = ThemeMode.System,
    val amoled: Boolean = false,
    val themeSource: ThemeSource = ThemeSource.Preset(ThemePreset.Ink.id),
    val rememberedPresetId: String = ThemePreset.Ink.id,
    val artworkColors: Boolean = false,
    val crashReportsEnabled: Boolean = false,
    val crashReportsAvailable: Boolean = false,
    val nextUpRule: NextUpRule = NextUpRule.SameContext,
    val telegram: AuthState = AuthState.Unavailable,
)

class SettingsViewModel(
    private val settings: SettingsRepository,
    repository: LibraryRepository,
    private val crashReportsAvailable: Boolean = false,
    telegramAuth: Flow<AuthState> = flowOf(AuthState.Unavailable),
) : ViewModel() {
    private val appearance = combine(
        settings.themeMode,
        settings.amoled,
        settings.themeSource,
        settings.themePresetId,
        settings.artworkColors,
    ) { mode, amoled, source, presetId, artwork ->
        Appearance(mode, amoled, source, presetId, artwork)
    }

    private val base = combine(
        settings.hideDuplicates,
        repository.observeSummary(),
        appearance,
        settings.crashReportsEnabled,
        settings.nextUpRule,
    ) { hide, summary, look, crashReports, rule ->
        SettingsUiState(
            hideDuplicates = hide,
            duplicateGroups = summary.clusterCount,
            themeMode = look.mode,
            amoled = look.amoled,
            themeSource = look.source,
            rememberedPresetId = look.presetId,
            artworkColors = look.artworkColors,
            crashReportsEnabled = crashReports,
            crashReportsAvailable = crashReportsAvailable,
            nextUpRule = NextUpRule.fromKey(rule),
        )
    }

    val state: StateFlow<SettingsUiState> = combine(base, telegramAuth) { ui, auth ->
        ui.copy(telegram = auth)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setHideDuplicates(enabled: Boolean) {
        viewModelScope.launch { settings.setHideDuplicates(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setAmoled(enabled: Boolean) {
        viewModelScope.launch { settings.setAmoled(enabled) }
    }

    fun setThemeSource(source: ThemeSource) {
        viewModelScope.launch { settings.setThemeSource(source) }
    }

    fun setArtworkColors(enabled: Boolean) {
        viewModelScope.launch { settings.setArtworkColors(enabled) }
    }

    fun setCrashReportsEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setCrashReportsEnabled(enabled) }
    }

    fun setNextUpRule(rule: NextUpRule) {
        viewModelScope.launch { settings.setNextUpRule(rule.storageKey()) }
    }
}

private data class Appearance(
    val mode: ThemeMode,
    val amoled: Boolean,
    val source: ThemeSource,
    val presetId: String,
    val artworkColors: Boolean,
)
