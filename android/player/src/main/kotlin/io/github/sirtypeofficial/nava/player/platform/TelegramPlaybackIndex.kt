// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyId
import java.util.concurrent.ConcurrentHashMap

class TelegramPlaybackIndex {
    private val fileIds = ConcurrentHashMap<String, Int>()
    private val links = ConcurrentHashMap<String, String>()

    fun rememberAll(ids: Map<String, Int>) {
        fileIds.clear()
        fileIds.putAll(ids)
    }

    fun rememberLinks(paths: Map<String, String>) {
        links.clear()
        paths.forEach { (id, path) ->
            if (path.isNotBlank()) links[id] = path
        }
    }

    fun clear() {
        fileIds.clear()
        links.clear()
    }

    fun fileId(copyId: CopyId): Int? = fileIds[copyId.value]

    fun linkedPath(copyId: CopyId): String? = links[copyId.value]
}
