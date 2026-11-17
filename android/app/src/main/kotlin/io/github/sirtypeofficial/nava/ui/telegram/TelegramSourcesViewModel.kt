// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.telegram

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.ChatSyncStatus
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

enum class TelegramSourceSync { Idle, Syncing, Synced, Error }

data class TelegramSourceRow(
    val id: Long,
    val title: String,
    val kind: TelegramChatKind,
    val selected: Boolean,
    val sync: TelegramSourceSync = TelegramSourceSync.Idle,
    val songCount: Int = 0,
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
    private val syncTracks: suspend () -> List<ChatSyncStatus>,
    private val rememberChats: suspend (List<TelegramChat>, Set<Long>) -> Unit = { _, _ -> },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val mutable = MutableStateFlow(TelegramSourcesUiState())
    val state: StateFlow<TelegramSourcesUiState> = mutable.asStateFlow()
    private var loadedChats: List<TelegramChat> = emptyList()
    private var syncingIds: Set<Long> = emptySet()
    private var failedIds: Set<Long> = emptySet()
    private var songCounts: Map<Long, Int> = emptyMap()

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
            loadedChats = chats
            withContext(ioDispatcher) { runCatching { rememberChats(chats, selected) } }
            publish(selected, loading = false, error = false)
            runSync(selected)
        }
    }

    fun toggle(chatId: Long, selected: Boolean) {
        viewModelScope.launch {
            val ids = withContext(ioDispatcher) {
                val next = readSelected().toMutableSet()
                if (selected) next += chatId else next -= chatId
                writeSelected(next)
                rememberChats(loadedChats, next)
                next
            }
            publish(ids, loading = false, error = false)
            runSync(ids)
        }
    }

    fun retry(chatId: Long) {
        viewModelScope.launch {
            val ids = withContext(ioDispatcher) { readSelected() }
            if (chatId !in ids) return@launch
            runSync(ids)
        }
    }

    private suspend fun runSync(selected: Set<Long>) {
        syncingIds = selected
        publish(selected, loading = mutable.value.loading, error = false)
        val outcomes = withContext(ioDispatcher) { runCatching { syncTracks() } }
        syncingIds = emptySet()
        val list = outcomes.getOrNull()
        if (list == null) {
            failedIds = selected
        } else {
            failedIds = list.filter { it.failed }.map { it.chatId }.toSet()
            songCounts = list.associate { it.chatId to it.songs }
        }
        publish(selected, loading = false, error = false)
    }

    private fun publish(selected: Set<Long>, loading: Boolean, error: Boolean) {
        mutable.value = TelegramSourcesUiState(
            loading = loading,
            query = mutable.value.query,
            error = error,
            rows = loadedChats.map { chat ->
                val on = chat.id in selected
                TelegramSourceRow(
                    id = chat.id,
                    title = chat.title,
                    kind = chat.kind,
                    selected = on,
                    sync = when {
                        !on -> TelegramSourceSync.Idle
                        chat.id in syncingIds -> TelegramSourceSync.Syncing
                        chat.id in failedIds -> TelegramSourceSync.Error
                        chat.id in songCounts -> TelegramSourceSync.Synced
                        else -> TelegramSourceSync.Idle
                    },
                    songCount = songCounts[chat.id] ?: 0,
                )
            },
        )
    }
}
