// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.HIDDEN_KIND_SONG
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.songHiddenKey
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.player.PlayerController
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PendingHide(val kind: String, val key: String)

class TrackHideViewModel(
    private val library: LibraryRepository,
    private val player: PlayerController,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val mutable = MutableStateFlow<PendingHide?>(null)
    val pending: StateFlow<PendingHide?> = mutable.asStateFlow()
    private var generation = 0
    private var undoneTicket = -1
    private var undoKey: String? = null

    /**
     * Posts the notice before any database work.
     * A queued copy is removed by itself. A song that is not queued does not touch the playlist.
     * The sheet can dismiss on this turn; the insert continues on [ioDispatcher].
     */
    fun hide(copyId: String, mediaStoreId: Long?, label: String) {
        val shown = songHiddenKey(mediaStoreId, null, null, copyId)
        val ticket = ++generation
        undoKey = shown
        mutable.value = PendingHide(HIDDEN_KIND_SONG, shown)
        player.dropQueued(CopyId(copyId))
        viewModelScope.launch(ioDispatcher) {
            val stored = library.hideSong(copyId, mediaStoreId, label)
            if (undoneTicket == ticket) {
                if (stored.isNotEmpty()) library.unhide(HIDDEN_KIND_SONG, stored)
                return@launch
            }
            if (ticket != generation || stored.isEmpty()) {
                if (ticket == generation && mutable.value?.key == shown) {
                    undoKey = null
                    mutable.value = null
                }
                return@launch
            }
            undoKey = stored
        }
    }

    fun undo() {
        val key = undoKey ?: mutable.value?.key ?: return
        undoneTicket = generation
        undoKey = null
        mutable.value = null
        viewModelScope.launch(ioDispatcher) {
            library.unhide(HIDDEN_KIND_SONG, key)
        }
    }

    fun consume() {
        undoKey = null
        mutable.value = null
    }
}
