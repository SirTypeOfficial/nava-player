// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import io.github.sirtypeofficial.nava.model.CopyId
import java.util.concurrent.ConcurrentHashMap

class TelegramPlaybackIndex {
    private val fileIds = ConcurrentHashMap<String, Int>()

    fun rememberAll(ids: Map<String, Int>) {
        fileIds.clear()
        fileIds.putAll(ids)
    }

    fun clear() {
        fileIds.clear()
    }

    fun fileId(copyId: CopyId): Int? = fileIds[copyId.value]
}
