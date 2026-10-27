// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.telegram

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.telegram.TelegramChat
import io.github.sirtypeofficial.nava.telegram.TelegramChatKind
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TelegramSourceRow(
    val id: Long,
    val title: String,
    val kind: TelegramChatKind,
    val selected: Boolean,
)

data class TelegramSourcesUiState(
    val loading: Boolean = true,
    val query: String = "",
    val rows: List<TelegramSourceRow> = emptyList(),
    val error: Boolean = false,
)

fun List<TelegramSourceRow>.matchingTitle(query: String): List<TelegramSourceRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return this
    return filter { it.title.contains(needle, ignoreCase = true) }
}

class TelegramSourcesViewModel(
    private val loadChats: suspend () -> List<TelegramChat>,
    private val readSelected: suspend () -> Set<Long>,
    private val writeSelected: suspend (Set<Long>) -> Unit,
    private val syncTracks: suspend () -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val mutable = MutableStateFlow(TelegramSourcesUiState())
    val state: StateFlow<TelegramSourcesUiState> = mutable.asStateFlow()

    fun setQuery(value: String) {
        mutable.update { it.copy(query = value) }
    }

    fun refresh() {
        viewModelScope.launch {
            mutable.update { it.copy(loading = true, error = false) }
            val selected = withContext(ioDispatcher) { readSelected() }
            val loaded = withContext(ioDispatcher) { runCatching { loadChats() } }
            val chats = loaded.getOrNull()
            if (chats == null) {
                mutable.update { it.copy(loading = false, error = true) }
                return@launch
            }
            mutable.value = TelegramSourcesUiState(
                loading = false,
                query = mutable.value.query,
                rows = chats.map { chat ->
                    TelegramSourceRow(
                        id = chat.id,
                        title = chat.title,
                        kind = chat.kind,
                        selected = chat.id in selected,
                    )
                },
            )
            withContext(ioDispatcher) { runCatching { syncTracks() } }
        }
    }

    fun toggle(chatId: Long, selected: Boolean) {
        viewModelScope.launch {
            mutable.update { ui ->
                ui.copy(rows = ui.rows.map { row -> if (row.id == chatId) row.copy(selected = selected) else row })
            }
            withContext(ioDispatcher) {
                val ids = readSelected().toMutableSet()
                if (selected) ids += chatId else ids -= chatId
                writeSelected(ids)
                runCatching { syncTracks() }
            }
        }
    }
}
