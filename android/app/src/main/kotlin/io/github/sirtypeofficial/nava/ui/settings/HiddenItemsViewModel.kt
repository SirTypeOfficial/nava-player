// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.HiddenItem
import io.github.sirtypeofficial.nava.library.LibraryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal fun hiddenItemsCountText(count: Int, nothingHidden: String, counted: String): String =
    if (count == 0) nothingHidden else counted

internal fun hiddenItemLabels(items: List<HiddenItem>): List<String> = items.map { it.label }

class HiddenItemsViewModel(
    private val library: LibraryRepository,
) : ViewModel() {
    val items: StateFlow<List<HiddenItem>> = library.observeHidden()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun unhide(item: HiddenItem) {
        viewModelScope.launch { library.unhide(item.kind, item.key) }
    }

    fun unhideAll() {
        viewModelScope.launch { library.unhideAll() }
    }
}
