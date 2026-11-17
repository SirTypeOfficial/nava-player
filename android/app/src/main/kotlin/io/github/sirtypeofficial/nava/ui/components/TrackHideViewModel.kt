// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.HIDDEN_KIND_SONG
import io.github.sirtypeofficial.nava.library.LibraryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PendingHide(val kind: String, val key: String)

class TrackHideViewModel(
    private val library: LibraryRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val mutable = MutableStateFlow<PendingHide?>(null)
    val pending: StateFlow<PendingHide?> = mutable.asStateFlow()

    fun hide(copyId: String, mediaStoreId: Long?, label: String) {
        viewModelScope.launch {
            val key = withContext(ioDispatcher) { library.hideSong(copyId, mediaStoreId, label) }
            if (key.isNotEmpty()) mutable.value = PendingHide(HIDDEN_KIND_SONG, key)
        }
    }

    fun undo() {
        val item = mutable.value ?: return
        mutable.value = null
        viewModelScope.launch {
            withContext(ioDispatcher) { library.unhide(item.kind, item.key) }
        }
    }

    fun consume() {
        mutable.value = null
    }
}
