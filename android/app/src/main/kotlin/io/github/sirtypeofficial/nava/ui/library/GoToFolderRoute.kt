// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import org.koin.core.context.GlobalContext

@Composable
fun GoToFolderRoute(
    encoded: String,
    onBack: () -> Unit,
    onBlocked: () -> Unit,
) {
    val argument = remember(encoded) { folderJumpArgument(encoded) }
    if (argument == null) {
        LaunchedEffect(encoded) { onBack() }
        return
    }
    var open by remember(encoded) { mutableStateOf(argument.kind == FolderJumpKind.Telegram) }
    LaunchedEffect(encoded) {
        if (argument.kind != FolderJumpKind.Local) return@LaunchedEffect
        val koin = GlobalContext.get()
        val hidden = hiddenFolderKeys(koin.get<LibraryRepository>().observeHidden().first())
        val scan = koin.get<SettingsRepository>().libraryScan.first()
        if (folderJumpBlocked(argument.folderKey, hidden, scan)) {
            open = false
            onBlocked()
        } else {
            open = true
        }
    }
    if (!open) return
    when (argument.kind) {
        FolderJumpKind.Local -> FolderSongsRoute(
            folder = argument.folderKey,
            onBack = onBack,
            highlightCopyId = argument.copyId,
        )
        FolderJumpKind.Telegram -> TelegramGroupSongsRoute(
            groupId = argument.folderKey,
            onBack = onBack,
            highlightCopyId = argument.copyId,
        )
    }
}
