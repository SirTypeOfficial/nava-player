// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.telegram

import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.TelegramImportStore
import io.github.sirtypeofficial.nava.library.TelegramLibrarySync
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import kotlinx.coroutines.flow.first
import org.koin.core.module.Module
import org.koin.dsl.module

class SettingsTelegramImportStore(
    private val settings: SettingsRepository,
) : TelegramImportStore {
    override suspend fun selectedChatIds(): Set<Long> = settings.telegramChatIds.first()

    override suspend fun setSelectedChatIds(ids: Set<Long>) = settings.setTelegramChatIds(ids)

    override suspend fun cursors(): Map<Long, Long> = settings.telegramSyncCursors.first()

    override suspend fun setCursor(chatId: Long, messageId: Long) = settings.setTelegramSyncCursor(chatId, messageId)

    override suspend fun clearCursor(chatId: Long) = settings.clearTelegramSyncCursor(chatId)

    override suspend fun clear() = settings.clearTelegramLibraryState()
}

fun telegramSyncModule(): Module = module {
    single<TelegramImportStore> { SettingsTelegramImportStore(get()) }
    single { TelegramLibrarySync(get<TelegramClient>(), get<LibraryRepository>(), get()) }
}
