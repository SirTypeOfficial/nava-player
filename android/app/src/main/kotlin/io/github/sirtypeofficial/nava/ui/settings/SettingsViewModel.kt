// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val hideDuplicates: Boolean = false,
    val duplicateGroups: Int = 0,
)

class SettingsViewModel(
    private val settings: SettingsRepository,
    repository: LibraryRepository,
) : ViewModel() {
    val state: StateFlow<SettingsUiState> = combine(
        settings.hideDuplicates,
        repository.observeSummary(),
    ) { hide, summary ->
        SettingsUiState(hideDuplicates = hide, duplicateGroups = summary.clusterCount)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setHideDuplicates(enabled: Boolean) {
        viewModelScope.launch { settings.setHideDuplicates(enabled) }
    }
}
