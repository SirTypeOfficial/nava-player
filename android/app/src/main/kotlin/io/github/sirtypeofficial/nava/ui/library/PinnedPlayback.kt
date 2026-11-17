// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.library.LibraryQuery
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.PinnedFolderKind
import io.github.sirtypeofficial.nava.player.PlayRequest
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import kotlinx.coroutines.flow.first

internal suspend fun playPinnedFolder(
    repository: LibraryRepository,
    player: PlayerController,
    settings: SettingsRepository,
    key: String,
    kind: PinnedFolderKind,
    shuffle: Boolean,
) {
    val hide = settings.hideDuplicates.first()
    val query = when (kind) {
        PinnedFolderKind.Local -> LibraryQuery(folderPrefix = key, hideDuplicates = hide)
        PinnedFolderKind.TelegramGroup -> LibraryQuery(telegramGroup = key, hideDuplicates = hide)
    }
    val loaded = repository.songs(query, null, Int.MAX_VALUE).items
    val rows = if (kind == PinnedFolderKind.Local) {
        loaded.sortedWith { left, right -> compareFileName(left, right) }
    } else {
        loaded
    }
    if (rows.isEmpty()) return
    player.play(
        PlayRequest(
            copyIds = rows.map { it.copy.id },
            startIndex = 0,
            contextLabel = null,
            shuffle = shuffle,
            context = QueueContext.Folder(key),
        ),
    )
}
